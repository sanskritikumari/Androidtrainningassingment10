package com.example.jetpackshop

import android.graphics.Bitmap
import android.util.Log
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.services.storage.TestStorage
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestName
import org.junit.runner.RunWith

/**
 * Drives the real app on the emulator. Each test starts a fresh Activity (and so a fresh ViewModel),
 * saves screenshots and a line per check into results/.
 */
@RunWith(AndroidJUnit4::class)
class ShopUiTest {

    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    @get:Rule val testName = TestName()

    private val log = StringBuilder()

    private fun tag(t: String, unmerged: Boolean = false) = rule.onNodeWithTag(t, useUnmergedTree = unmerged)

    private fun click(t: String, scroll: Boolean = false) {
        tag(t).apply { if (scroll) performScrollTo() }.performClick()
        rule.waitForIdle()
    }

    private fun header(expected: String) {
        tag("level_header").assertTextEquals(expected)
        log.appendLine("  breadcrumb: $expected")
    }

    /** Replace the text of a field, then hide the soft keyboard so it cannot cover the next tap. */
    private fun type(t: String, text: String, clear: Boolean = true) {
        runCatching { tag(t).performScrollTo() }   // only if it sits in a scrolling container
        if (clear) tag(t).performTextClearance()
        tag(t).performTextInput(text)
        rule.waitForIdle()
        runCatching { Espresso.closeSoftKeyboard() }
        rule.waitForIdle()
    }

    private fun note(s: String) { log.appendLine("  $s") }

    private fun shot(name: String) {
        rule.waitForIdle()
        Thread.sleep(400)
        runCatching {
            val bmp = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            TestStorage().openOutputFile("screenshots/$name.png").use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }.onFailure { Log.w("ShopUiTest", "screenshot failed", it) }
    }

    private fun save() {
        runCatching {
            TestStorage().openOutputFile("results/${testName.methodName}.txt")
                .use { it.write("${testName.methodName}: PASSED\n$log".toByteArray()) }
        }
    }

    // ---------------------------------------------------------------- i. default template

    @Test fun t1_defaultTemplateGreetingAndState() {
        tag("greeting").assertTextEquals("Hello Android!")
        header("Level 1 · Home")
        tag("counter_button").assertTextContains("Clicked 0 times")
        repeat(3) { click("counter_button") }
        tag("counter_button").assertTextContains("Clicked 3 times")
        note("counter after 3 taps: 'Clicked 3 times' (remember + recomposition)")
        shot("01_home_default_template")

        type("name_field", "Priya")
        tag("greeting").assertTextEquals("Hello Priya!")
        note("typed 'Priya' → Greeting shows 'Hello Priya!'")
        shot("02_home_name_changed")

        click("tab_cart")
        tag("cart_greeting").assertTextEquals("Hi Priya, your cart")
        note("Cart tab reads the same shared name: 'Hi Priya, your cart'")
        save()
    }

    // ---------------------------------------------------------------- ii. multi-level navigation

    @Test fun t2_fourLevelNavigationAndTabBackStacks() {
        click("tab_shop");          header("Level 1 · Shop");                       shot("03_shop_L1_categories")
        click("category_bakery");   header("Level 2 · Shop › Bakery");              shot("04_shop_L2_bakery")
        click("item_8");            header("Level 3 · Shop › Bakery › Sourdough");  shot("05_shop_L3_item")
        click("edit_name");         header("Level 4 · Shop › … › item 8 › Edit");   shot("06_shop_L4_edit")

        // switch tab and come back: the Shop tab's back stack (level 4) is restored
        click("tab_learn");         header("Level 1 · Learn")
        click("tab_shop");          header("Level 4 · Shop › … › item 8 › Edit")
        note("Learn tab and back → Shop restored at level 4 (saveState/restoreState)")

        click("back");              header("Level 3 · Shop › Bakery › Sourdough")
        click("back");              header("Level 2 · Shop › Bakery")
        click("back");              header("Level 1 · Shop")
        note("Up button walked back 4 → 1")

        // Learn tab: 3 levels
        click("tab_learn")
        click("open_terms");             header("Level 2 · Learn › Terminology");              shot("07_learn_L2_terminology")
        click("term_Recomposition");     header("Level 3 · Learn › Terminology › Recomposition")
        tag("term_title").assertTextEquals("Recomposition");                                   shot("08_learn_L3_term")
        save()
    }

    // ---------------------------------------------------------------- iv. passing data / results

    @Test fun t3_editScreenReturnsResultToPreviousScreen() {
        click("tab_shop"); click("category_bakery"); click("item_7")
        tag("detail_name").assertTextEquals("Croissant")
        click("edit_name")
        type("edit_name_field", "Butter croissant")
        shot("09_edit_typing")
        click("save_name")
        header("Level 3 · Shop › Bakery › Butter croissant")
        tag("detail_name").assertTextEquals("Butter croissant")
        note("level 4 returned 'Butter croissant' to level 3 via previousBackStackEntry.savedStateHandle")
        shot("10_detail_after_result")

        click("back")
        tag("item_name_7", unmerged = true).assertTextEquals("Butter croissant")
        note("level 2 list shows the new name (shared ViewModel)")
        shot("11_list_after_rename")
        save()
    }

    @Test fun t4_cartSharedAcrossScreensBadgeAndCheckout() {
        click("tab_shop"); click("category_fruits"); click("item_1")
        click("add_to_cart"); click("add_to_cart")
        tag("detail_in_cart").assertTextEquals("In cart: 2")
        tag("cart_badge", unmerged = true).assertTextEquals("2")
        note("2 × Apple → badge 2")

        click("back"); click("item_3"); click("add_to_cart")
        tag("cart_badge", unmerged = true).assertTextEquals("3")
        click("back")
        tag("item_3").assertTextContains("in cart: 1", substring = true)
        shot("12_list_shows_cart_counts")

        click("tab_home")
        tag("home_cart_count").assertTextEquals("Items in your cart: 3")
        note("Home tab: 'Items in your cart: 3'")

        click("tab_cart")
        tag("qty_1").assertTextEquals("2")
        tag("cart_total").assertTextEquals("Total: ₹176.00 (3 items)")         // (2×0.50 + 1.20) × 80
        tag("pie_chart").assertIsDisplayed()
        note("Cart: total ₹176.00 for 3 items, pie chart shown")
        shot("13_cart_with_pie")

        click("plus_3")
        tag("cart_total").assertTextEquals("Total: ₹272.00 (4 items)")
        tag("cart_badge", unmerged = true).assertTextEquals("4")
        click("minus_1"); click("minus_1")
        tag("cart_total").assertTextEquals("Total: ₹192.00 (2 items)")
        note("+/- in cart updates total and badge; apple removed at 0")

        click("checkout", scroll = true)
        shot("14_checkout_dialog")
        click("confirm_order")
        tag("order_title").assertTextEquals("✅ Order #1001 placed")
        header("Level 2 · Cart › Order #1001")
        tag("order_total").assertTextEquals("Total: ₹192.00")
        note("order id 1001 passed as a navigation argument")
        shot("15_order_confirmation")

        click("back")
        tag("cart_empty").assertIsDisplayed()
        note("back from order → empty cart (popUpTo removed the dialog step)")
        save()
    }

    @Test fun t5_ratingFromCustomViewUpdatesEverywhere() {
        click("tab_shop"); click("category_vegetables"); click("item_5")
        click("star_4")
        tag("rating_text").assertTextEquals("Rating: 4/5")
        note("tapped star 4 on custom RatingBar → 'Rating: 4/5'")
        shot("16_rating_set")
        click("back"); click("item_5")
        tag("rating_text").assertTextEquals("Rating: 4/5")
        note("leaving and re-opening the item keeps the rating (ViewModel)")
        save()
    }

    // ---------------------------------------------------------------- iii. components + custom views

    @Test fun t6_componentsGalleryAndCustomViews() {
        click("tab_learn"); click("open_components")
        header("Level 2 · Learn › Components")
        shot("17_components_top")

        click("checkbox", scroll = true)
        click("switch", scroll = true)
        click("radio_Large", scroll = true)
        click("chip_organic", scroll = true)
        click("fab", scroll = true); click("fab")
        type("gallery_text", "Hi", clear = false)
        tag("slider").performScrollTo().performSemanticsAction(SemanticsActions.SetProgress) { it(75f) }
        rule.waitForIdle()
        click("menu_button", scroll = true)
        shot("18_dropdown_open")
        click("menu_Favourite")
        tag("components_summary").assertTextEquals(
            "Summary: checkbox=true switch=true size=Large slider=75 chips=[Organic] menu=Favourite fab=2 text=\"Hi\"")
        note("every component changed its state: checkbox, switch, radio, chip, FAB, text field, slider, menu")
        shot("19_components_after")

        click("open_dialog", scroll = true)
        shot("20_alert_dialog")
        click("dialog_ok")

        click("to_custom_views", scroll = true)
        header("Level 3 · Learn › Components › Custom views")
        click("star_5")
        tag("demo_rating").assertTextEquals("Selected: 5 / 5")
        tag("slider_Green").performSemanticsAction(SemanticsActions.SetProgress) { it(100f) }
        tag("slider_Orange").performSemanticsAction(SemanticsActions.SetProgress) { it(0f) }
        tag("slider_Blue").performScrollTo().performSemanticsAction(SemanticsActions.SetProgress) { it(100f) }
        rule.waitForIdle()
        tag("pie_shares").performScrollTo().assertTextEquals("Shares: green 50 % · orange 0 % · blue 50 %")
        note("RatingBar 5/5; PieChartView (android.view.View via AndroidView) redrawn: 50/0/50")
        shot("21_custom_views")
        save()
    }
}
