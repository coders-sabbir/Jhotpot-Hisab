package com.cavelen.jhotpothisab.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.cavelen.jhotpothisab.domain.model.ThemeMode
import com.cavelen.jhotpothisab.ui.about.AboutScreen
import com.cavelen.jhotpothisab.ui.about.CAVELEN_MORE_APPS_URL
import com.cavelen.jhotpothisab.ui.theme.JhotpotHisabTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.Locale

class AboutScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun banglaDark393dp_displaysAllReferenceSectionsMoreAppsAndOfficialLogo() {
        val baseContext = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val bnConfig = Configuration(baseContext.resources.configuration).apply { setLocale(Locale("bn")) }
        val bnContext = baseContext.createConfigurationContext(bnConfig)
        var backClicked = false
        var openedUrl: String? = null

        composeRule.setContent {
            CompositionLocalProvider(
                LocalContext provides bnContext,
                LocalConfiguration provides bnConfig
            ) {
                JhotpotHisabTheme(themeMode = ThemeMode.DARK) {
                    Box(modifier = Modifier.width(393.dp).height(851.dp)) {
                        AboutScreen(
                            onBack = { backClicked = true },
                            onOpenUrl = { url ->
                                openedUrl = url
                                true
                            }
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText("অ্যাপ সম্পর্কে").assertIsDisplayed()
        composeRule.onNodeWithText("About Jhotpot Hisab").assertIsDisplayed()
        composeRule.onNodeWithTag("about_official_logo").assertIsDisplayed()
        composeRule.onNodeWithTag("about_app_name").assertIsDisplayed()
        composeRule.onNodeWithText("দোকানের হিসাব, মুহূর্তেই!").assertIsDisplayed()
        composeRule.onNodeWithTag("about_version_badge").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("মূল বৈশিষ্ট্য").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("দ্রুত হিসাব").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("বিল তৈরি").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("বিক্রির রিপোর্ট").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText("অফলাইন ব্যবহার").onFirst().performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("আরও অ্যাপস দেখুন").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Cavelen Software Ltd.-এর আরও অ্যাপস দেখুন").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("about_more_apps_card").performScrollTo().performClick()
        assertEquals(CAVELEN_MORE_APPS_URL, openedUrl)
        assertEquals("https://www.software.cavelen.com", openedUrl)

        composeRule.onNodeWithText("Cavelen Software Ltd.").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("about_back_button").performClick()
        assertTrue(backClicked)
    }

    @Test
    fun englishLightCompact320dpAndLargeFont_adaptsAndShowsErrorIfLinkCannotOpen() {
        val baseContext = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val enConfig = Configuration(baseContext.resources.configuration).apply { setLocale(Locale.ENGLISH) }
        val enContext = baseContext.createConfigurationContext(enConfig)

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalContext provides enContext,
                LocalConfiguration provides enConfig,
                LocalDensity provides Density(baseDensity.density, 1.4f)
            ) {
                JhotpotHisabTheme(themeMode = ThemeMode.LIGHT) {
                    Box(modifier = Modifier.width(320.dp).height(568.dp)) {
                        AboutScreen(
                            onBack = {},
                            onOpenUrl = { false }
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText("About App").assertIsDisplayed()
        val logoBounds = composeRule.onNodeWithTag("about_official_logo").getUnclippedBoundsInRoot()
        assertTrue(logoBounds.right <= 320.dp)

        composeRule.onNodeWithText("Key Features").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Fast Calculation").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Explore More Apps").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Discover more apps by Cavelen Software Ltd.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Cavelen Software Ltd.").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("about_more_apps_card").performScrollTo().performClick()
        composeRule.onNodeWithText("Unable to open the link").assertIsDisplayed()
    }
}
