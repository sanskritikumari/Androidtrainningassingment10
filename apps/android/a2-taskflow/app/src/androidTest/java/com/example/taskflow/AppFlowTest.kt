package com.example.taskflow

import android.graphics.Bitmap
import android.util.Log
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.services.storage.TestStorage
import com.example.taskflow.ui.tasks.TestTags
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * CONCEPT: Instrumented end-to-end UI tests with the Compose testing APIs.
 * They launch the REAL app (real Hilt graph, Room database, DataStore and Service)
 * on an emulator and drive it the way a user would. Each test saves screenshots.
 */
@RunWith(AndroidJUnit4::class)
class AppFlowTest {

    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private val id = System.currentTimeMillis().toString().takeLast(5)

    // ---------- helpers ----------

    private fun waitForText(text: String, timeout: Long = 15_000) = compose.waitUntil(timeout) {
        compose.onAllNodesWithText(text, substring = true, useUnmergedTree = true)
            .fetchSemanticsNodes().isNotEmpty()
    }

    private fun waitForNoText(text: String, timeout: Long = 15_000) = compose.waitUntil(timeout) {
        compose.onAllNodesWithText(text, substring = true, useUnmergedTree = true)
            .fetchSemanticsNodes().isEmpty()
    }

    private fun waitForTag(tag: String, present: Boolean = true, timeout: Long = 15_000) =
        compose.waitUntil(timeout) {
            compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() == present
        }

    /** Clicks the Text itself (unmerged), so it works inside any button, chip or FAB. */
    private fun clickText(text: String, substring: Boolean = false) =
        compose.onNodeWithText(text, substring = substring, useUnmergedTree = true).performClick()

    private fun field(label: String) = compose.onNode(hasSetTextAction() and hasText(label))

    private fun row(title: String) = compose.onNodeWithTag(TestTags.taskRow(title))

    private fun addTask(title: String, description: String = "") {
        waitForTag(TestTags.ADD_TASK_FAB)
        compose.onNodeWithTag(TestTags.ADD_TASK_FAB).performClick()
        waitForText("Add task")
        field("Title").performTextInput(title)
        if (description.isNotEmpty()) field("Description").performTextInput(description)
        clickText("Add task")
        waitForTag(TestTags.taskRow(title))   // saved in Room -> Flow -> list
        waitForNoText("Add task")
    }

    private fun screenshot(name: String) {
        runCatching {
            compose.waitForIdle()
            val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
            TestStorage().openOutputFile("screenshots/$name.png").use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }.onFailure { Log.w("AppFlowTest", "Screenshot $name failed", it) }
    }

    // ---------- tests ----------

    @Test fun addTask_appearsInList() {
        addTask("Buy milk $id", "Two litres, low fat")
        row("Buy milk $id").assertExists()
        screenshot("01_task_list")
    }

    @Test fun search_filtersTheList() {
        addTask("Alpha $id")
        addTask("Beta $id")
        compose.onNode(hasSetTextAction()).performTextInput("Alpha $id")
        waitForTag(TestTags.taskRow("Beta $id"), present = false)   // debounced Room query
        row("Alpha $id").assertExists()
        screenshot("02_search")
    }

    @Test fun editTask_changesPriority() {
        addTask("Edit me $id")
        row("Edit me $id").performClick()
        waitForText("Save changes")
        clickText("High")
        screenshot("03_task_detail")
        clickText("Save changes")
        waitForNoText("Save changes")
        waitForTag(TestTags.taskRow("Edit me $id"))
        waitForText("High")
    }

    @Test fun swipeToDelete_thenUndo() {
        addTask("Swipe me $id")
        row("Swipe me $id").performTouchInput { swipeLeft() }
        waitForText("Deleted")
        waitForTag(TestTags.taskRow("Swipe me $id"), present = false)
        screenshot("04_undo_snackbar")
        clickText("Undo")
        waitForTag(TestTags.taskRow("Swipe me $id"))
    }

    @Test fun settings_nameAppearsInGreeting() {
        compose.onNodeWithContentDescription("Settings").performClick()
        waitForText("Your name")
        field("Your name").performTextInput("Asha")
        clickText("Save")
        screenshot("05_settings")
        compose.onNodeWithContentDescription("Back").performClick()
        waitForText("Hi, Asha")
        screenshot("06_greeting")
    }

    @Test fun focusSession_showsLiveBannerAndStops() {
        addTask("Focus task $id")
        row("Focus task $id").performClick()
        waitForText("Start focus")
        clickText("Start focus", substring = true)
        waitForText(" left")               // live countdown from the Service's StateFlow
        screenshot("07_focus_running")
        compose.onNodeWithContentDescription("Back").performClick()
        waitForText("Focusing on")         // banner on the list screen
        screenshot("08_focus_banner")
        clickText("Stop")
        waitForNoText("Focusing on")
    }
}
