package com.cavelen.jhotpothisab.ui

import androidx.activity.compose.LocalActivityResultRegistryOwner
import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cavelen.jhotpothisab.domain.model.AppLanguage
import com.cavelen.jhotpothisab.domain.model.AppPreferences
import com.cavelen.jhotpothisab.domain.model.BillCurrency
import com.cavelen.jhotpothisab.domain.model.ThemeMode
import com.cavelen.jhotpothisab.ui.settings.SettingsScreen
import com.cavelen.jhotpothisab.ui.theme.JhotpotHisabTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.Locale

class SettingsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Composable
    private fun SettingsHarness(
        preferences: AppPreferences,
        onSelectLanguage: (AppLanguage) -> Unit,
        onSelectThemeMode: (ThemeMode) -> Unit,
        onSelectCurrency: (BillCurrency) -> Unit = {},
        onOpenAbout: () -> Unit = {},
        onBack: () -> Unit = {},
        lastSubscriptionFailed: Boolean = false,
        systemNotificationsEnabledOverride: Boolean? = true,
        requiresRuntimePermissionOverride: Boolean? = false,
        canPromptRuntimePermissionOverride: Boolean? = true,
        onToggleUpdateNotifications: (Boolean, Boolean) -> Unit = { _, _ -> },
        onRetryUpdateNotifications: (Boolean) -> Unit = {},
        onRequestPermissionSystemPrompt: (() -> Unit)? = null,
        onOpenSystemNotificationSettings: (() -> Unit)? = null,
        width: Dp = 393.dp,
        height: Dp = 851.dp,
        fontScale: Float = 1.0f
    ) {
        val baseContext = LocalContext.current
        val baseDensity = LocalDensity.current
        val localizedContext = Configuration(baseContext.resources.configuration).run {
            setLocale(Locale(preferences.language.code))
            baseContext.createConfigurationContext(this)
        }
        key(preferences.language) {
            CompositionLocalProvider(
                LocalActivityResultRegistryOwner provides checkNotNull(LocalActivityResultRegistryOwner.current),
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedContext.resources.configuration,
                LocalDensity provides Density(baseDensity.density, fontScale)
            ) {
                JhotpotHisabTheme(themeMode = preferences.themeMode) {
                    Box(modifier = Modifier.width(width).height(height)) {
                        SettingsScreen(
                            preferences = preferences,
                            onSelectLanguage = onSelectLanguage,
                            onSelectThemeMode = onSelectThemeMode,
                            onSelectCurrency = onSelectCurrency,
                            onOpenAbout = onOpenAbout,
                            onBack = onBack,
                            lastSubscriptionFailed = lastSubscriptionFailed,
                            systemNotificationsEnabledOverride = systemNotificationsEnabledOverride,
                            requiresRuntimePermissionOverride = requiresRuntimePermissionOverride,
                            canPromptRuntimePermissionOverride = canPromptRuntimePermissionOverride,
                            onToggleUpdateNotifications = onToggleUpdateNotifications,
                            onRetryUpdateNotifications = onRetryUpdateNotifications,
                            onRequestPermissionSystemPrompt = onRequestPermissionSystemPrompt,
                            onOpenSystemNotificationSettings = onOpenSystemNotificationSettings
                        )
                    }
                }
            }
        }
    }

    @Test
    fun settings393dp_switchesBanglaEnglishThemeAndNavigatesAboutAndBack() {
        var prefs by mutableStateOf(AppPreferences(language = AppLanguage.BANGLA, themeMode = ThemeMode.DARK))
        var aboutOpened = false
        var backClicked = false

        composeRule.setContent {
            SettingsHarness(
                preferences = prefs,
                onSelectLanguage = { prefs = prefs.copy(language = it) },
                onSelectThemeMode = { prefs = prefs.copy(themeMode = it) },
                onSelectCurrency = { prefs = prefs.copy(currency = it) },
                onOpenAbout = { aboutOpened = true },
                onBack = { backClicked = true }
            )
        }

        // Bangla defaults & horizontal 3-card theme layout on 393dp
        composeRule.onNodeWithText("সেটিংস").assertIsDisplayed()
        composeRule.onNodeWithTag("lang_bn_button").assertIsSelected()
        composeRule.onNodeWithTag("theme_dark_button").assertIsSelected()

        val darkBounds = composeRule.onNodeWithTag("theme_dark_button").getUnclippedBoundsInRoot()
        val lightBounds = composeRule.onNodeWithTag("theme_light_button").getUnclippedBoundsInRoot()
        val sysBounds = composeRule.onNodeWithTag("theme_system_button").getUnclippedBoundsInRoot()
        assertTrue(darkBounds.left < lightBounds.left)
        assertTrue(lightBounds.left < sysBounds.left)
        assertTrue(sysBounds.right <= 393.dp)

        // Switch to English & Light mode
        composeRule.onNodeWithTag("lang_en_button").performClick()
        assertEquals(AppLanguage.ENGLISH, prefs.language)
        composeRule.onNodeWithText("Settings").assertIsDisplayed()
        composeRule.onNodeWithTag("lang_en_button").assertIsSelected()

        composeRule.onNodeWithTag("theme_light_button").performClick()
        assertEquals(ThemeMode.LIGHT, prefs.themeMode)
        composeRule.onNodeWithTag("theme_light_button").assertIsSelected()

        composeRule.onNodeWithTag("theme_system_button").performClick()
        assertEquals(ThemeMode.SYSTEM, prefs.themeMode)
        composeRule.onNodeWithTag("theme_system_button").assertIsSelected()

        // Currency selection & About + Footer scrollable reachability
        for (currency in listOf(BillCurrency.EUR, BillCurrency.USD, BillCurrency.CNY, BillCurrency.BDT)) {
            composeRule.onNodeWithTag("currency_value_text").performScrollTo().performClick()
            composeRule.onNodeWithTag("currency_option_${currency.name}").performClick()
            composeRule.runOnIdle { assertEquals(currency, prefs.currency) }
        }
        composeRule.onNodeWithTag("settings_about_card").performScrollTo().performClick()
        assertTrue(aboutOpened)

        composeRule.onNodeWithTag("offline_info_footer").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("settings_back_button").performClick()
        assertTrue(backClicked)
    }

    @Test
    fun compactPhone320dpAndLargeFont_adaptsThemeCardsAndScrollsWithoutOverflow() {
        val prefs = AppPreferences(language = AppLanguage.BANGLA, themeMode = ThemeMode.DARK)

        composeRule.setContent {
            SettingsHarness(
                preferences = prefs,
                onSelectLanguage = {},
                onSelectThemeMode = {},
                width = 320.dp,
                height = 568.dp,
                fontScale = 1.4f
            )
        }

        val langEnBounds = composeRule.onNodeWithTag("lang_en_button").getUnclippedBoundsInRoot()
        assertTrue(langEnBounds.right <= 320.dp)

        // Theme cards adapt vertically under 320dp + 1.4f font scale so Bangla labels never clip
        val darkBounds = composeRule.onNodeWithTag("theme_dark_button").getUnclippedBoundsInRoot()
        val sysBounds = composeRule.onNodeWithTag("theme_system_button").getUnclippedBoundsInRoot()
        assertTrue(sysBounds.top >= darkBounds.bottom)
        assertTrue(sysBounds.right <= 320.dp)

        composeRule.onNodeWithTag("offline_info_footer").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun updateNotifications_showsRationaleDialogBeforePermissionPrompt() {
        val prefs = AppPreferences(
            language = AppLanguage.ENGLISH,
            themeMode = ThemeMode.DARK,
            updateNotificationsEnabled = false
        )
        var systemPermissionPromptTriggered = false

        composeRule.setContent {
            SettingsHarness(
                preferences = prefs,
                onSelectLanguage = {},
                onSelectThemeMode = {},
                systemNotificationsEnabledOverride = false,
                requiresRuntimePermissionOverride = true,
                canPromptRuntimePermissionOverride = true,
                onRequestPermissionSystemPrompt = { systemPermissionPromptTriggered = true }
            )
        }

        composeRule.onNodeWithTag("update_notifications_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("notification_rationale_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("notification_rationale_allow").performClick()
        assertTrue(systemPermissionPromptTriggered)
    }

    @Test
    fun updateNotifications_whenPermissionDeniedShowsSettingsActionAndDoesNotRepeatPrompt() {
        val prefs = AppPreferences(
            language = AppLanguage.ENGLISH,
            themeMode = ThemeMode.DARK,
            updateNotificationsEnabled = true,
            fcmTopicSubscribed = false,
            notificationPermissionAsked = true
        )
        var openedSystemSettings = false

        composeRule.setContent {
            SettingsHarness(
                preferences = prefs,
                onSelectLanguage = {},
                onSelectThemeMode = {},
                systemNotificationsEnabledOverride = false,
                requiresRuntimePermissionOverride = true,
                canPromptRuntimePermissionOverride = false,
                onOpenSystemNotificationSettings = { openedSystemSettings = true }
            )
        }

        composeRule.onNodeWithTag("notification_permission_required_text")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("open_system_notification_settings_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertTrue(openedSystemSettings)
    }

    @Test
    fun updateNotifications_whenOnShowsNoTestingButton() {
        composeRule.setContent {
            SettingsHarness(
                preferences = AppPreferences(
                    language = AppLanguage.ENGLISH,
                    themeMode = ThemeMode.DARK,
                    updateNotificationsEnabled = true,
                    fcmTopicSubscribed = true
                ),
                onSelectLanguage = {},
                onSelectThemeMode = {},
                systemNotificationsEnabledOverride = true,
                requiresRuntimePermissionOverride = false
            )
        }

        composeRule.onNodeWithTag("notification_diagnostics").assertDoesNotExist()
        composeRule.onNodeWithText("Check notifications").assertDoesNotExist()
    }

    @Test
    fun updateNotifications_whenSubscriptionFailsShowsRetryButton() {
        val prefs = AppPreferences(
            language = AppLanguage.BANGLA,
            themeMode = ThemeMode.DARK,
            updateNotificationsEnabled = true,
            fcmTopicSubscribed = false
        )
        var retried = false

        composeRule.setContent {
            SettingsHarness(
                preferences = prefs,
                onSelectLanguage = {},
                onSelectThemeMode = {},
                lastSubscriptionFailed = true,
                systemNotificationsEnabledOverride = true,
                requiresRuntimePermissionOverride = false,
                onRetryUpdateNotifications = { retried = true }
            )
        }

        composeRule.onNodeWithTag("notification_error_text")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("retry_update_notifications_button")
            .performScrollTo()
            .performClick()
        assertTrue(retried)
    }
}
