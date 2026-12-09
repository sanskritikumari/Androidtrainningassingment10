package com.example.conceptsdemo

import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.Log
import android.view.View
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.openActionBarOverflowOrOptionsMenu
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.NoMatchingViewException
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.services.storage.TestStorage
import com.example.conceptsdemo.ui.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented Espresso tests: launch the real app on an emulator and use it like a user
 * (Activity + Fragments + ViewModel + Room + RecyclerView + Intents + SharedPreferences).
 */
@RunWith(AndroidJUnit4::class)
class AppFlowTest {

    @get:Rule val rule = ActivityScenarioRule(MainActivity::class.java)

    private val id = System.currentTimeMillis().toString().takeLast(5)

    /** Room writes are asynchronous, so poll until the view shows up (max ~10 s). */
    private fun waitForText(text: String) {
        repeat(50) {
            try {
                onView(withText(text)).check(matches(isDisplayed())); return
            } catch (e: Throwable) {
                if (e !is NoMatchingViewException && e !is AssertionError) throw e
                Thread.sleep(200)
            }
        }
        onView(withText(text)).check(matches(isDisplayed()))
    }

    private fun addTask(title: String) {
        onView(withId(R.id.fab)).perform(click())
        onView(withId(R.id.title_input)).perform(replaceText(title), closeSoftKeyboard())
        onView(withId(R.id.desc_input)).perform(replaceText("Added by the UI test"), closeSoftKeyboard())
        onView(withId(R.id.save_button)).perform(click())
        waitForText(title)
    }

    private fun screenshot(scenario: ActivityScenario<*>, name: String) {
        scenario.onActivity { activity ->
            runCatching {
                val root: View = activity.window.decorView
                val bmp = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
                root.draw(Canvas(bmp))
                TestStorage().openOutputFile("screenshots/$name.png").use {
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
            }.onFailure { Log.w("AppFlowTest", "Screenshot $name failed", it) }
        }
    }

    @Test fun addTask_showsInRecyclerView() {
        addTask("Buy milk $id")
        screenshot(rule.scenario, "01_task_list")
    }

    @Test fun openTask_showsDetailActivity() {
        addTask("Detail $id")
        onView(withText("Detail $id")).perform(click())
        onView(withId(R.id.share_button)).check(matches(isDisplayed()))
        waitForText("Status: pending")   // loaded from Room via the Intent extra
        pressBack()
        waitForText("Detail $id")
        screenshot(rule.scenario, "02_back_on_list")
    }

    @Test fun emptyTitle_isRejected() {
        onView(withId(R.id.fab)).perform(click())
        onView(withId(R.id.save_button)).perform(click())
        waitForText("Title is required")
        screenshot(rule.scenario, "03_validation")
    }

    @Test fun settings_nameShowsInToolbar() {
        openActionBarOverflowOrOptionsMenu(ApplicationProvider.getApplicationContext())
        onView(withText("Settings")).perform(click())
        onView(withId(R.id.name_input)).perform(replaceText("Asha"), closeSoftKeyboard())
        onView(withId(R.id.save_button)).perform(click())
        waitForText("Hi, Asha")      // MainActivity.onResume re-reads SharedPreferences
        screenshot(rule.scenario, "04_greeting")
    }
}
