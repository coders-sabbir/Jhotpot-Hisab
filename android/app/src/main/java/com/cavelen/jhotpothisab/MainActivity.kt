package com.cavelen.jhotpothisab

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.view.ContextThemeWrapper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.cavelen.jhotpothisab.ui.components.LocalBillCurrency
import com.cavelen.jhotpothisab.ui.components.LocalShopProfile
import com.cavelen.jhotpothisab.ui.components.ShopProfile
import com.cavelen.jhotpothisab.domain.model.AppLanguage
import com.cavelen.jhotpothisab.notifications.NotificationChannelManager
import com.cavelen.jhotpothisab.notifications.NotificationPayloadParser
import com.cavelen.jhotpothisab.notifications.NotificationTapAction
import com.cavelen.jhotpothisab.notifications.UpdateNotificationConstants
import com.cavelen.jhotpothisab.ui.about.AboutScreen
import com.cavelen.jhotpothisab.ui.calculator.CalculatorScreen
import com.cavelen.jhotpothisab.ui.credit.CustomerLedgerScreen
import com.cavelen.jhotpothisab.ui.credit.LocalCustomers
import com.cavelen.jhotpothisab.ui.history.HistoryScreen
import com.cavelen.jhotpothisab.ui.settings.SettingsScreen
import com.cavelen.jhotpothisab.ui.splash.SplashScreen
import com.cavelen.jhotpothisab.ui.theme.JhotpotHisabTheme
import com.cavelen.jhotpothisab.viewmodel.CalculatorViewModel
import com.cavelen.jhotpothisab.viewmodel.CustomerLedgerViewModel
import com.cavelen.jhotpothisab.viewmodel.HistoryViewModel
import com.cavelen.jhotpothisab.viewmodel.JhotpotHisabViewModelFactory
import com.cavelen.jhotpothisab.viewmodel.SettingsViewModel
import java.util.Locale

private object Routes {
    const val SPLASH = "splash"
    const val CALCULATOR = "calculator"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val LEDGER = "ledger"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleNotificationTapIntent(intent)

        val app = application as JhotpotHisabApp
        val savedStateFactory = JhotpotHisabViewModelFactory(app, this)
        val simpleFactory = JhotpotHisabViewModelFactory.simpleFactory(app)

        setContent {
            val settingsViewModel: SettingsViewModel = viewModel(factory = simpleFactory)
            val prefs = settingsViewModel.preferences.collectAsStateWithLifecycle().value ?: return@setContent
            val calculatorViewModel: CalculatorViewModel = viewModel(factory = savedStateFactory)
            val historyViewModel: HistoryViewModel = viewModel(factory = simpleFactory)
            val ledgerViewModel: CustomerLedgerViewModel = viewModel(factory = simpleFactory)

            val isSyncingNotificationPref by settingsViewModel.isSyncingNotificationPref.collectAsStateWithLifecycle()
            val lastSubscriptionFailed by settingsViewModel.lastSubscriptionFailed.collectAsStateWithLifecycle()
            val notificationFeedback by settingsViewModel.notificationFeedback.collectAsStateWithLifecycle()
            val calculatorUiState by calculatorViewModel.uiState.collectAsStateWithLifecycle()

            val baseContext = LocalContext.current

            LaunchedEffect(Unit) {
                settingsViewModel.syncNotificationStateWithSystem(
                    NotificationChannelManager.areAppNotificationsEnabled(baseContext)
                )
            }

            LaunchedEffect(prefs.language) {
                Locale.setDefault(Locale(prefs.language.code))
                runCatching {
                    NotificationChannelManager.ensureAppUpdatesChannel(baseContext, prefs.language)
                }
            }

            val localizedContext = remember(prefs.language, baseContext) {
                createLocalizedContext(baseContext, prefs.language)
            }
            val navController = rememberNavController()

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalBillCurrency provides prefs.currency,
                LocalCustomers provides ledgerViewModel.customers,
                LocalShopProfile provides ShopProfile(prefs.shopName, prefs.shopPhone),
                LocalConfiguration provides localizedContext.resources.configuration
            ) {
                JhotpotHisabTheme(themeMode = prefs.themeMode) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.SPLASH
                    ) {
                        composable(Routes.SPLASH) {
                            SplashScreen(
                                onFinished = {
                                    navController.navigate(Routes.CALCULATOR) {
                                        launchSingleTop = true
                                        popUpTo(Routes.SPLASH) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(Routes.CALCULATOR) {
                            CalculatorScreen(
                                uiState = calculatorUiState,
                                onSelectActiveInput = calculatorViewModel::selectActiveInput,
                                onChangeUnit = calculatorViewModel::changeUnit,
                                onKeypadAction = calculatorViewModel::onKeypadAction,
                                onQuickCash = calculatorViewModel::setQuickCash,
                                onEnterPressed = { calculatorViewModel.onEnterPressed(prefs.currency) },
                                onAddButtonPressed = calculatorViewModel::onAddButtonPressed,
                                onCompleteSaleOrFocusPayment = { calculatorViewModel.completeSaleOrFocusPayment(prefs.currency) },
                                onEditItem = calculatorViewModel::startEditItem,
                                onProductNameChange = calculatorViewModel::setEditingProductName,
                                onCancelEdit = calculatorViewModel::cancelEdit,
                                onDeleteItem = calculatorViewModel::deleteItem,
                                onClearAllItems = calculatorViewModel::clearAllItems,
                                onResetBill = calculatorViewModel::resetNewBill,
                                onConsumeSaleSaved = calculatorViewModel::consumeSaleSavedEvent,
                                onSaveCredit = { name -> calculatorViewModel.completeSale(prefs.currency, name) },
                                onDismissCredit = calculatorViewModel::dismissCreditForm,
                                onOpenHistory = { navController.navigate(Routes.HISTORY) },
                                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                onOpenLedger = { navController.navigate(Routes.LEDGER) }
                            )
                        }

                        composable(Routes.LEDGER) {
                            val customers by ledgerViewModel.customers.collectAsStateWithLifecycle()
                            CustomerLedgerScreen(
                                customers = customers,
                                onReceivePayment = ledgerViewModel::receivePayment,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.HISTORY) {
                            val historyUiState by historyViewModel.uiState.collectAsStateWithLifecycle()
                            HistoryScreen(
                                uiState = historyUiState,
                                onSelectPeriod = historyViewModel::selectPeriod,
                                onNavigatePeriod = historyViewModel::navigatePeriod,
                                onSelectDate = historyViewModel::selectDate,
                                onSelectWeek = historyViewModel::selectWeek,
                                onSelectMonth = historyViewModel::selectMonth,
                                onSelectBill = historyViewModel::selectBill,
                                onUpdatePayment = historyViewModel::updatePayment,
                                onDeleteBill = historyViewModel::deleteBill,
                                onConsumeDeletedEvent = historyViewModel::consumeBillDeletedEvent,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                preferences = prefs,
                                onSelectLanguage = settingsViewModel::setLanguage,
                                onSelectCurrency = settingsViewModel::setCurrency,
                                onSelectThemeMode = settingsViewModel::setThemeMode,
                                onOpenAbout = { navController.navigate(Routes.ABOUT) },
                                onBack = { navController.popBackStack() },
                                isSyncingNotificationPref = isSyncingNotificationPref,
                                lastSubscriptionFailed = lastSubscriptionFailed,
                                notificationFeedback = notificationFeedback,
                                onToggleUpdateNotifications = settingsViewModel::setUpdateNotificationsEnabled,
                                onRetryUpdateNotifications = settingsViewModel::retryUpdateNotificationSubscription,
                                onSyncNotificationSystemState = settingsViewModel::syncNotificationStateWithSystem,
                                onMarkNotificationPermissionAsked = settingsViewModel::markNotificationPermissionAsked,
                                onNotificationPermissionDenied = settingsViewModel::onNotificationPermissionDenied,
                                onConsumeNotificationFeedback = settingsViewModel::consumeNotificationFeedback,
                                onSaveShopProfile = settingsViewModel::setShopProfile
                            )
                        }

                        composable(Routes.ABOUT) {
                            AboutScreen(
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationTapIntent(intent)
    }

    private fun handleNotificationTapIntent(intent: Intent?) {
        val extras = intent?.extras ?: return
        val explicitUrl = extras.getString(UpdateNotificationConstants.EXTRA_NOTIFICATION_PLAY_STORE_URL)
        val payloadMap = buildMap<String, String> {
            for (key in extras.keySet()) {
                val value = extras.getString(key)
                if (value != null) {
                    put(key, value)
                }
            }
        }

        val validatedUrl = NotificationPayloadParser.validatePlayStoreUrl(explicitUrl)
            ?: when (val action = NotificationPayloadParser.resolveTapAction(payloadMap)) {
                is NotificationTapAction.OpenPlayStore -> action.url
                NotificationTapAction.OpenApp -> null
            }

        // Consume payload extras so configuration changes do not re-trigger external launches.
        intent.removeExtra(UpdateNotificationConstants.EXTRA_NOTIFICATION_PLAY_STORE_URL)
        intent.removeExtra(UpdateNotificationConstants.KEY_OPEN_TARGET)
        intent.removeExtra(UpdateNotificationConstants.KEY_PLAY_STORE_URL)
        intent.removeExtra(UpdateNotificationConstants.KEY_UPDATE_URL)
        intent.removeExtra(UpdateNotificationConstants.KEY_URL)

        if (validatedUrl != null) {
            runCatching {
                startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(validatedUrl)).apply {
                        if (validatedUrl.startsWith("https://", ignoreCase = true)) {
                            addCategory(Intent.CATEGORY_BROWSABLE)
                        }
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        }
    }
}

private fun createLocalizedContext(base: Context, language: AppLanguage): Context {
    val locale = Locale(language.code)
    val config = Configuration(base.resources.configuration)
    config.setLocale(locale)
    // Keep the Activity in the context chain so permission launchers and dialogs
    // can find their ActivityResultRegistryOwner after applying the app language.
    return ContextThemeWrapper(base, 0).apply {
        applyOverrideConfiguration(config)
    }
}
