package com.cavelen.jhotpothisab.ui

import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import com.cavelen.jhotpothisab.MainActivity
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class MainActivityRegressionTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun waitForTag(tag: String) {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag(tag).assertIsDisplayed()
    }

    private fun saveScreenshot(name: String) {
        composeRule.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        // AGP collects this directory before uninstalling the test app.
        val outputPath = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")
            ?.takeIf { it.isNotBlank() } ?: return
        val directory = File(outputPath)
        if (directory.isDirectory || directory.mkdirs()) {
            UiDevice.getInstance(instrumentation).takeScreenshot(File(directory, "$name.png"))
        }
    }

    private fun selectTheme(tag: String) {
        composeRule.onNodeWithTag(tag).performClick()
        // DataStore persists settings asynchronously on the real Activity.
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching { composeRule.onNodeWithTag(tag).assertIsSelected() }.isSuccess
        }
    }

    @Test
    fun keypadStartsAt123_andSettingsSurvivesNavigationRecreationAndPermissionRationale() {
        waitForTag("settings_button")
        val rows = listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9))
            .map { row ->
                row.map { digit ->
                    composeRule.onNodeWithTag("key_$digit").assertIsDisplayed()
                        .fetchSemanticsNode().boundsInRoot
                }
            }
        for (row in rows) {
            assertTrue(row[0].left < row[1].left && row[1].left < row[2].left)
            assertTrue(row.all { it.top == row[0].top })
        }
        assertTrue(rows[0][0].bottom <= rows[1][0].top)
        assertTrue(rows[1][0].bottom <= rows[2][0].top)
        saveScreenshot("calculator")

        composeRule.onNodeWithTag("settings_button").performClick()
        waitForTag("settings_header_title")
        composeRule.onNodeWithTag("lang_bn_button").assertIsSelected()
        saveScreenshot("settings")
        selectTheme("theme_light_button")
        selectTheme("theme_dark_button")

        composeRule.activityRule.scenario.recreate()
        waitForTag("settings_header_title")
        val notificationSwitch = composeRule.onNodeWithTag("update_notifications_switch").performScrollTo()
        notificationSwitch.assertIsDisplayed()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationSwitch.performClick()
            waitForTag("notification_rationale_dialog")
            composeRule.onNodeWithTag("notification_rationale_later").performClick()
        }

        composeRule.onNodeWithTag("settings_back_button").performClick()
        waitForTag("settings_button")
        repeat(2) {
            composeRule.onNodeWithTag("settings_button").performClick()
            waitForTag("settings_header_title")
            composeRule.onNodeWithTag("settings_back_button").performClick()
            waitForTag("settings_button")
        }
    }
}
