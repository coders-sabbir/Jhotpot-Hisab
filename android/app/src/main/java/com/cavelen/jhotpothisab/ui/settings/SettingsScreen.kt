package com.cavelen.jhotpothisab.ui.settings

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.cavelen.jhotpothisab.R
import com.cavelen.jhotpothisab.domain.model.BillCurrency
import com.cavelen.jhotpothisab.domain.model.AppLanguage
import com.cavelen.jhotpothisab.domain.model.AppPreferences
import com.cavelen.jhotpothisab.domain.model.ThemeMode
import com.cavelen.jhotpothisab.notifications.NotificationChannelManager
import com.cavelen.jhotpothisab.ui.theme.LocalUseDarkTheme
import com.cavelen.jhotpothisab.viewmodel.NotificationFeedbackType

@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onOpenAbout: () -> Unit,
    onBack: () -> Unit,
    onSelectCurrency: (BillCurrency) -> Unit,
    isSyncingNotificationPref: Boolean = false,
    lastSubscriptionFailed: Boolean = false,
    notificationFeedback: NotificationFeedbackType? = null,
    systemNotificationsEnabledOverride: Boolean? = null,
    requiresRuntimePermissionOverride: Boolean? = null,
    canPromptRuntimePermissionOverride: Boolean? = null,
    onToggleUpdateNotifications: (enabled: Boolean, systemNotificationsAllowed: Boolean) -> Unit = { _, _ -> },
    onRetryUpdateNotifications: (systemNotificationsAllowed: Boolean) -> Unit = {},
    onSyncNotificationSystemState: (Boolean) -> Unit = {},
    onMarkNotificationPermissionAsked: () -> Unit = {},
    onNotificationPermissionDenied: () -> Unit = {},
    onConsumeNotificationFeedback: () -> Unit = {},
    onRequestPermissionSystemPrompt: (() -> Unit)? = null,
    onOpenSystemNotificationSettings: (() -> Unit)? = null,
    onSaveShopProfile: (name: String, phone: String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val useDarkTheme = LocalUseDarkTheme.current
    val palette = settingsPalette(useDarkTheme)
    val reducedMotion = rememberReducedMotion()
    val density = LocalDensity.current
    val snackbarHostState = remember { SnackbarHostState() }

    var systemNotificationsEnabled by remember(context, systemNotificationsEnabledOverride) {
        mutableStateOf(
            systemNotificationsEnabledOverride
                ?: NotificationChannelManager.areAppNotificationsEnabled(context)
        )
    }
    var hasRuntimePermission by remember(context, requiresRuntimePermissionOverride) {
        mutableStateOf(
            requiresRuntimePermissionOverride?.let { !it }
                ?: NotificationChannelManager.hasNotificationPermission(context)
        )
    }
    var showPermissionRationaleDialog by remember { mutableStateOf(false) }
    var showNotificationDiagnostics by remember { mutableStateOf(false) }
    if (showNotificationDiagnostics) {
        NotificationDiagnosticsDialog(preferences.language) { showNotificationDiagnostics = false }
    }

    val refreshSystemNotificationState: () -> Boolean = {
        val enabledNow = systemNotificationsEnabledOverride
            ?: NotificationChannelManager.areAppNotificationsEnabled(context)
        val permissionNow = requiresRuntimePermissionOverride?.let { !it }
            ?: NotificationChannelManager.hasNotificationPermission(context)
        systemNotificationsEnabled = enabledNow
        hasRuntimePermission = permissionNow
        enabledNow
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val enabledNow = refreshSystemNotificationState()
        if (granted && enabledNow) {
            onToggleUpdateNotifications(true, true)
        } else {
            onNotificationPermissionDenied()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val enabledNow = refreshSystemNotificationState()
                onSyncNotificationSystemState(enabledNow)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val msgEnabled = stringResource(R.string.notifications_enabled_msg)
    val msgDisabled = stringResource(R.string.notifications_disabled_msg)
    val msgPermissionRequired = stringResource(R.string.notifications_permission_required)
    val msgNotConfigured = stringResource(R.string.notifications_sync_not_configured)
    val msgUnableToEnable = stringResource(R.string.notifications_unable_to_enable)

    LaunchedEffect(notificationFeedback) {
        val feedback = notificationFeedback ?: return@LaunchedEffect
        val message = when (feedback) {
            NotificationFeedbackType.ENABLED -> msgEnabled
            NotificationFeedbackType.DISABLED -> msgDisabled
            NotificationFeedbackType.PERMISSION_REQUIRED -> msgPermissionRequired
            NotificationFeedbackType.FIREBASE_NOT_CONFIGURED -> msgNotConfigured
            NotificationFeedbackType.UNABLE_TO_ENABLE -> msgUnableToEnable
        }
        snackbarHostState.showSnackbar(message)
        onConsumeNotificationFeedback()
    }

    val openSystemSettingsAction: () -> Unit = {
        if (onOpenSystemNotificationSettings != null) {
            onOpenSystemNotificationSettings()
        } else {
            runCatching {
                context.startActivity(
                    NotificationChannelManager.buildAppNotificationSettingsIntent(context)
                )
            }
        }
    }

    val canPromptPermission: () -> Boolean = {
        canPromptRuntimePermissionOverride ?: run {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                false
            } else {
                val activity = context.findActivity()
                !preferences.notificationPermissionAsked ||
                    (activity != null && ActivityCompat.shouldShowRequestPermissionRationale(
                        activity,
                        Manifest.permission.POST_NOTIFICATIONS
                    ))
            }
        }
    }

    val handleNotificationSwitchChange: (Boolean) -> Unit = { requestedEnabled ->
        if (!requestedEnabled) {
            onToggleUpdateNotifications(false, systemNotificationsEnabled)
        } else {
            val enabledNow = refreshSystemNotificationState()
            val needsRuntimePermission = requiresRuntimePermissionOverride
                ?: (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasRuntimePermission)

            when {
                needsRuntimePermission && canPromptPermission() -> {
                    showPermissionRationaleDialog = true
                }
                needsRuntimePermission -> {
                    // Permission was previously denied permanently; do not spam system dialog.
                    onToggleUpdateNotifications(true, false)
                }
                !enabledNow -> {
                    onToggleUpdateNotifications(true, false)
                }
                else -> {
                    onToggleUpdateNotifications(true, true)
                }
            }
        }
    }

    if (showPermissionRationaleDialog) {
        NotificationPermissionRationaleDialog(
            palette = palette,
            onAllow = {
                showPermissionRationaleDialog = false
                onMarkNotificationPermissionAsked()
                if (onRequestPermissionSystemPrompt != null) {
                    onRequestPermissionSystemPrompt()
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    val enabledNow = refreshSystemNotificationState()
                    onToggleUpdateNotifications(true, enabledNow)
                }
            },
            onDismiss = {
                showPermissionRationaleDialog = false
            }
        )
    }

    val isSwitchChecked = preferences.updateNotificationsEnabled &&
        systemNotificationsEnabled &&
        preferences.fcmTopicSubscribed

    val showPermissionRequired = !systemNotificationsEnabled &&
        (preferences.updateNotificationsEnabled || preferences.notificationPermissionAsked)

    val showRetryError = systemNotificationsEnabled &&
        preferences.updateNotificationsEnabled &&
        !preferences.fcmTopicSubscribed &&
        (lastSubscriptionFailed || !isSyncingNotificationPref)

    Scaffold(
        containerColor = palette.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(palette.background)
        ) {
            val compactWidth = maxWidth < 360.dp
            val compactHeight = maxHeight < 620.dp
            val compact = compactWidth || compactHeight
            val isLargeFont = density.fontScale >= 1.3f
            val stackLanguageOptions = maxWidth < 300.dp || density.fontScale >= 1.55f
            val useHorizontalThemeList = maxWidth < 350.dp || isLargeFont
            val outerPadH = if (compactWidth) 12.dp else if (maxWidth >= 600.dp) 24.dp else 16.dp
            val outerPadV = if (compact) 12.dp else 16.dp
            val cardSpacing = if (compact) 12.dp else 14.dp

            Column(modifier = Modifier.fillMaxSize()) {
                SettingsHeader(
                    title = stringResource(R.string.settings_title),
                    subtitle = stringResource(R.string.settings_subtitle),
                    palette = palette,
                    compact = compact,
                    onBack = onBack
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                            )
                        ),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 640.dp)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = outerPadH, vertical = outerPadV),
                        verticalArrangement = Arrangement.spacedBy(cardSpacing)
                    ) {
                        // 1. Language Selection Card
                        SettingsSectionCard(palette = palette, compact = compact) {
                            SettingsSectionHeader(
                                icon = Icons.Rounded.Language,
                                title = stringResource(R.string.language_label),
                                subtitle = stringResource(R.string.language_subtitle),
                                palette = palette,
                                compact = compact
                            )

                            if (stackLanguageOptions) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    LanguageOption(
                                        title = stringResource(R.string.lang_bangla),
                                        subtitle = stringResource(R.string.lang_bangla_sub),
                                        selected = preferences.language == AppLanguage.BANGLA,
                                        palette = palette,
                                        reducedMotion = reducedMotion,
                                        compact = compact,
                                        onClick = { onSelectLanguage(AppLanguage.BANGLA) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("lang_bn_button")
                                    )
                                    LanguageOption(
                                        title = stringResource(R.string.lang_english),
                                        subtitle = null,
                                        selected = preferences.language == AppLanguage.ENGLISH,
                                        palette = palette,
                                        reducedMotion = reducedMotion,
                                        compact = compact,
                                        onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("lang_en_button")
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
                                ) {
                                    LanguageOption(
                                        title = stringResource(R.string.lang_bangla),
                                        subtitle = stringResource(R.string.lang_bangla_sub),
                                        selected = preferences.language == AppLanguage.BANGLA,
                                        palette = palette,
                                        reducedMotion = reducedMotion,
                                        compact = compact,
                                        onClick = { onSelectLanguage(AppLanguage.BANGLA) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("lang_bn_button")
                                    )
                                    LanguageOption(
                                        title = stringResource(R.string.lang_english),
                                        subtitle = null,
                                        selected = preferences.language == AppLanguage.ENGLISH,
                                        palette = palette,
                                        reducedMotion = reducedMotion,
                                        compact = compact,
                                        onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("lang_en_button")
                                    )
                                }
                            }
                        }

                        // 2. Theme Selection Card
                        SettingsSectionCard(palette = palette, compact = compact) {
                            SettingsSectionHeader(
                                icon = Icons.Rounded.Palette,
                                title = stringResource(R.string.theme_label),
                                subtitle = stringResource(R.string.theme_subtitle),
                                palette = palette,
                                compact = compact
                            )

                            if (useHorizontalThemeList) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("theme_options_container"),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ThemeOption(
                                        icon = Icons.Rounded.DarkMode,
                                        title = stringResource(R.string.theme_dark),
                                        subtitle = stringResource(R.string.theme_dark_sub),
                                        selected = preferences.themeMode == ThemeMode.DARK,
                                        palette = palette,
                                        reducedMotion = reducedMotion,
                                        horizontalCompactRow = true,
                                        onClick = { onSelectThemeMode(ThemeMode.DARK) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("theme_dark_button")
                                    )
                                    ThemeOption(
                                        icon = Icons.Rounded.LightMode,
                                        title = stringResource(R.string.theme_light),
                                        subtitle = stringResource(R.string.theme_light_sub),
                                        selected = preferences.themeMode == ThemeMode.LIGHT,
                                        palette = palette,
                                        reducedMotion = reducedMotion,
                                        horizontalCompactRow = true,
                                        onClick = { onSelectThemeMode(ThemeMode.LIGHT) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("theme_light_button")
                                    )
                                    ThemeOption(
                                        icon = Icons.Rounded.Smartphone,
                                        title = stringResource(R.string.theme_system),
                                        subtitle = stringResource(R.string.theme_system_sub),
                                        selected = preferences.themeMode == ThemeMode.SYSTEM,
                                        palette = palette,
                                        reducedMotion = reducedMotion,
                                        horizontalCompactRow = true,
                                        onClick = { onSelectThemeMode(ThemeMode.SYSTEM) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("theme_system_button")
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("theme_options_container"),
                                    horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
                                ) {
                                    ThemeOption(
                                        icon = Icons.Rounded.DarkMode,
                                        title = stringResource(R.string.theme_dark),
                                        subtitle = stringResource(R.string.theme_dark_sub),
                                        selected = preferences.themeMode == ThemeMode.DARK,
                                        palette = palette,
                                        reducedMotion = reducedMotion,
                                        horizontalCompactRow = false,
                                        onClick = { onSelectThemeMode(ThemeMode.DARK) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("theme_dark_button")
                                    )
                                    ThemeOption(
                                        icon = Icons.Rounded.LightMode,
                                        title = stringResource(R.string.theme_light),
                                        subtitle = stringResource(R.string.theme_light_sub),
                                        selected = preferences.themeMode == ThemeMode.LIGHT,
                                        palette = palette,
                                        reducedMotion = reducedMotion,
                                        horizontalCompactRow = false,
                                        onClick = { onSelectThemeMode(ThemeMode.LIGHT) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("theme_light_button")
                                    )
                                    ThemeOption(
                                        icon = Icons.Rounded.Smartphone,
                                        title = stringResource(R.string.theme_system),
                                        subtitle = stringResource(R.string.theme_system_sub),
                                        selected = preferences.themeMode == ThemeMode.SYSTEM,
                                        palette = palette,
                                        reducedMotion = reducedMotion,
                                        horizontalCompactRow = false,
                                        onClick = { onSelectThemeMode(ThemeMode.SYSTEM) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("theme_system_button")
                                    )
                                }
                            }
                        }

                        CurrencySelectionCard(
                            title = stringResource(R.string.currency_label),
                            subtitle = stringResource(R.string.currency_subtitle),
                            currency = preferences.currency,
                            onSelectCurrency = onSelectCurrency,
                            palette = palette,
                            compact = compact
                        )

                        ShopProfileCard(
                            shopName = preferences.shopName,
                            shopPhone = preferences.shopPhone,
                            palette = palette,
                            compact = compact,
                            onSave = onSaveShopProfile
                        )

                        // 4. Update Notifications Card (Opt-in FCM)
                        AppUpdateNotificationsCard(
                            checked = isSwitchChecked,
                            isSyncing = isSyncingNotificationPref,
                            showPermissionRequired = showPermissionRequired,
                            showRetryError = showRetryError,
                            desiredEnabled = preferences.updateNotificationsEnabled,
                            palette = palette,
                            compact = compact,
                            onCheckedChange = handleNotificationSwitchChange,
                            onRetry = {
                                val enabledNow = refreshSystemNotificationState()
                                onRetryUpdateNotifications(enabledNow)
                            },
                            onCancelOptIn = {
                                onToggleUpdateNotifications(false, systemNotificationsEnabled)
                            },
                            onOpenSystemSettings = openSystemSettingsAction
                        )

                        if (preferences.updateNotificationsEnabled) {
                            TextButton(onClick = { showNotificationDiagnostics = true },
                                modifier = Modifier.testTag("notification_diagnostics")) {
                                Text(stringResource(R.string.notification_diagnostics))
                            }
                        }

                        // 5. About App Card
                        AboutAppCard(
                            title = stringResource(R.string.about_app_label),
                            secondaryTitle = stringResource(R.string.about_app_subtitle_alt),
                            developerText = stringResource(R.string.developed_by_company),
                            palette = palette,
                            compact = compact,
                            onClick = onOpenAbout
                        )

                        // 6. Minimal Offline Storage Footer
                        OfflineInfoFooter(
                            text = stringResource(R.string.offline_storage_footer),
                            palette = palette,
                            compact = compact
                        )
                    }
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
