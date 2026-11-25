package com.cavelen.jhotpothisab.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.cavelen.jhotpothisab.domain.model.BillCurrency
import com.cavelen.jhotpothisab.data.local.AppPreferencesRepository
import com.cavelen.jhotpothisab.data.repository.InMemoryBillStorage
import com.cavelen.jhotpothisab.domain.calculator.KeypadAction
import com.cavelen.jhotpothisab.domain.model.ActiveInput
import com.cavelen.jhotpothisab.domain.model.AppLanguage
import com.cavelen.jhotpothisab.domain.model.AppPreferences
import com.cavelen.jhotpothisab.domain.model.CalculatorMode
import com.cavelen.jhotpothisab.domain.model.ThemeMode
import com.cavelen.jhotpothisab.domain.model.UnitType
import com.cavelen.jhotpothisab.notifications.AppUpdateTopicManager
import com.cavelen.jhotpothisab.notifications.NotificationPreferenceCoordinator
import com.cavelen.jhotpothisab.notifications.NotificationToggleOutcome
import com.cavelen.jhotpothisab.notifications.TopicSyncResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class ProcessDeathAndOfflineTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `recreating CalculatorViewModel with SavedStateHandle and Draft restores full billing state`() = runTest {
        val storage = InMemoryBillStorage()
        val savedStateHandle = SavedStateHandle()
        val initialVm = CalculatorViewModel(storage = storage, savedStateHandle = savedStateHandle)

        // Add first item: 2.5 kg x 60 = 150.00
        initialVm.onKeypadAction(KeypadAction.DIGIT_2)
        initialVm.onKeypadAction(KeypadAction.DECIMAL)
        initialVm.onKeypadAction(KeypadAction.DIGIT_5)
        initialVm.onEnterPressed()
        initialVm.onKeypadAction(KeypadAction.DIGIT_6)
        initialVm.onKeypadAction(KeypadAction.DIGIT_0)
        initialVm.onEnterPressed()

        // Start entering second item in Litres, advance to RATE, and partially type paid cash before process kill.
        initialVm.changeUnit(UnitType.L)
        initialVm.onKeypadAction(KeypadAction.DIGIT_1)
        initialVm.onKeypadAction(KeypadAction.DECIMAL)
        initialVm.onKeypadAction(KeypadAction.DIGIT_5)
        initialVm.onEnterPressed() // moves to RATE
        initialVm.onKeypadAction(KeypadAction.DIGIT_8)
        initialVm.onKeypadAction(KeypadAction.DIGIT_0)

        // Simulate OS killing process and recreating ViewModel with restored SavedStateHandle bundle.
        val bundleMap: Map<String, Any?> = savedStateHandle.keys().associateWith { key -> savedStateHandle.get<Any?>(key) }
        val restoredHandle = SavedStateHandle(bundleMap)
        val restoredVm = CalculatorViewModel(storage = storage, savedStateHandle = restoredHandle)

        val restoredState = restoredVm.uiState.value
        assertEquals(1, restoredState.items.size)
        assertEquals(BigDecimal("150.00"), restoredState.totalBill)
        assertEquals(UnitType.L, restoredState.unit)
        assertEquals("1.5", restoredState.quantityInput)
        assertEquals("80", restoredState.rateInput)
        assertEquals(ActiveInput.RATE, restoredState.activeInput)
        assertEquals(BigDecimal("120.00"), restoredState.currentItemPreview)
    }

    @Test
    fun `recreating CalculatorViewModel with SavedStateHandle alone recovers unit inputs and mode`() = runTest {
        val emptyDraftStorage = InMemoryBillStorage()
        val restoredHandle = SavedStateHandle(
            mapOf(
                "qty" to "3.75",
                "rate" to "120",
                "paid" to "500",
                "unit" to UnitType.PCS.name,
                "activeInput" to ActiveInput.PAYMENT.name,
                "mode" to CalculatorMode.PAYMENT.name
            )
        )

        val restoredVm = CalculatorViewModel(storage = emptyDraftStorage, savedStateHandle = restoredHandle)
        val state = restoredVm.uiState.value

        // PCS strips fractional portion during restoration just like interactive unit switching.
        assertEquals(UnitType.PCS, state.unit)
        assertEquals("3", state.quantityInput)
        assertEquals("120", state.rateInput)
        assertEquals("500", state.paidInput)
        assertEquals(ActiveInput.PAYMENT, state.activeInput)
        assertEquals(CalculatorMode.PAYMENT, state.mode)
        assertEquals(BigDecimal("360.00"), state.currentItemPreview)
    }

    @Test
    fun `rapid repeated billing cycles work cleanly completely offline without corrupted totals`() = runTest {
        val storage = InMemoryBillStorage()
        val vm = CalculatorViewModel(storage = storage)

        repeat(250) { cycle ->
            vm.onKeypadAction(KeypadAction.DIGIT_2)
            vm.onEnterPressed()
            vm.onKeypadAction(KeypadAction.DIGIT_5)
            vm.onKeypadAction(KeypadAction.DIGIT_0)
            vm.onEnterPressed()
            assertEquals("Cycle $cycle", 1, vm.uiState.value.items.size)

            vm.setQuickCash("100")
            vm.completeSale()
            assertTrue(vm.uiState.value.saleSavedEvent)
            vm.consumeSaleSavedEvent()
            assertTrue(vm.uiState.value.items.isEmpty())
        }

        val allBills = storage.observeCompletedBills().first()
        assertEquals(250, allBills.size)
        assertTrue(allBills.all { it.totalAmount == BigDecimal("100.00") })
    }

    @Test
    fun `disabling update notifications while offline marks pending unsubscribe and completes when online`() = runTest {
        val state = MutableStateFlow(
            AppPreferences(
                updateNotificationsEnabled = true,
                fcmTopicSubscribed = true,
                pendingTopicUnsubscribe = false
            )
        )
        val repo = object : AppPreferencesRepository {
            override val preferencesFlow: Flow<AppPreferences> = state.asStateFlow()
            override suspend fun setLanguage(language: AppLanguage) { state.value = state.value.copy(language = language) }
            override suspend fun setCurrency(currency: BillCurrency) { state.value = state.value.copy(currency = currency) }
            override suspend fun setThemeMode(themeMode: ThemeMode) { state.value = state.value.copy(themeMode = themeMode) }
            override suspend fun setUpdateNotificationsEnabled(enabled: Boolean) {
                state.value = state.value.copy(updateNotificationsEnabled = enabled)
            }
            override suspend fun setFcmTopicSubscribed(subscribed: Boolean) {
                state.value = state.value.copy(fcmTopicSubscribed = subscribed)
            }
            override suspend fun setPendingTopicUnsubscribe(pending: Boolean) {
                state.value = state.value.copy(pendingTopicUnsubscribe = pending)
            }
            override suspend fun setShopProfile(name: String, phone: String) {}
            override suspend fun setNotificationPermissionAsked(asked: Boolean) {
                state.value = state.value.copy(notificationPermissionAsked = asked)
            }
        }
        var online = false
        var unsubscribeAttempts = 0
        val flakyTopicManager = object : AppUpdateTopicManager {
            override suspend fun subscribeToAppUpdates(): TopicSyncResult =
                if (online) TopicSyncResult.Success else TopicSyncResult.Failure("Offline")
            override suspend fun unsubscribeFromAppUpdates(): TopicSyncResult {
                unsubscribeAttempts++
                return if (online) TopicSyncResult.Success else TopicSyncResult.Failure("Offline")
            }
        }

        val coordinator = NotificationPreferenceCoordinator(repo, flakyTopicManager)
        val offlineDisable = coordinator.setUpdateNotificationsEnabled(enabled = false, systemNotificationsAllowed = true)
        assertEquals(NotificationToggleOutcome.DISABLED, offlineDisable)
        assertFalse(state.value.updateNotificationsEnabled)
        assertFalse(state.value.fcmTopicSubscribed)
        assertTrue(state.value.pendingTopicUnsubscribe)

        // When network returns, reconciling clears pendingTopicUnsubscribe cleanly.
        online = true
        coordinator.reconcileWithSystemSettings(systemNotificationsAllowed = true)
        assertEquals(2, unsubscribeAttempts)
        assertFalse(state.value.pendingTopicUnsubscribe)
    }
}
