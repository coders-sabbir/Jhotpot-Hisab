package com.cavelen.jhotpothisab.ui

import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.cavelen.jhotpothisab.JhotpotHisabApp
import com.cavelen.jhotpothisab.MainActivity
import com.cavelen.jhotpothisab.domain.model.AppLanguage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test

class SplashLanguageTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun freshActivityShowsSavedLanguageFromSplashThroughCalculator() {
        val prefs = ApplicationProvider.getApplicationContext<JhotpotHisabApp>().preferencesDataStore
        val original = runBlocking { prefs.preferencesFlow.first().language }
        try {
            for ((language, title) in listOf(AppLanguage.ENGLISH to "Jhotpot Hisab", AppLanguage.BANGLA to "ঝটপট হিসাব")) {
                runBlocking { prefs.setLanguage(language) }
                compose.mainClock.autoAdvance = false
                ActivityScenario.launch(MainActivity::class.java).use {
                    compose.waitUntil(10_000) {
                        compose.mainClock.advanceTimeByFrame()
                        compose.onAllNodes(hasTestTag("splash_app_name"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
                    }
                    compose.onNodeWithTag("splash_app_name", useUnmergedTree = true).assertTextEquals(title)
                    compose.mainClock.autoAdvance = true
                    compose.waitUntil(10_000) {
                        compose.onAllNodes(hasTestTag("app_header_title")).fetchSemanticsNodes().isNotEmpty()
                    }
                    compose.onNodeWithTag("app_header_title").assertTextEquals(title)
                }
            }
        } finally {
            compose.mainClock.autoAdvance = true
            runBlocking { prefs.setLanguage(original) }
        }
    }
}
