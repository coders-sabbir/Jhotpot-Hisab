package com.cavelen.jhotpothisab.notifications

import com.cavelen.jhotpothisab.domain.model.BillCurrency
import com.cavelen.jhotpothisab.data.local.AppPreferencesRepository
import com.cavelen.jhotpothisab.domain.model.AppLanguage
import com.cavelen.jhotpothisab.domain.model.AppPreferences
import com.cavelen.jhotpothisab.domain.model.ThemeMode
import com.cavelen.jhotpothisab.viewmodel.NotificationFeedbackType
import com.cavelen.jhotpothisab.viewmodel.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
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

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationPreferenceCoordinatorTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakePreferencesRepository(
        initial: AppPreferences = AppPreferences()
    ) : AppPreferencesRepository {
        private val state = MutableStateFlow(initial)
        override val preferencesFlow: Flow<AppPreferences> = state.asStateFlow()
        val current: AppPreferences get() = state.value

        override suspend fun setLanguage(language: AppLanguage) {
            state.value = state.value.copy(language = language)
        }

        override suspend fun setCurrency(currency: BillCurrency) { state.value = state.value.copy(currency = currency) }
        override suspend fun setThemeMode(themeMode: ThemeMode) {
            state.value = state.value.copy(themeMode = themeMode)
        }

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

    private class FakeTopicManager(
        var nextSubscribeResult: TopicSyncResult = TopicSyncResult.Success,
        var nextUnsubscribeResult: TopicSyncResult = TopicSyncResult.Success
    ) : AppUpdateTopicManager {
        var subscribeCount = 0
        var unsubscribeCount = 0

        override suspend fun subscribeToAppUpdates(): TopicSyncResult {
            subscribeCount++
            return nextSubscribeResult
        }

        override suspend fun unsubscribeFromAppUpdates(): TopicSyncResult {
            unsubscribeCount++
            return nextUnsubscribeResult
        }
    }

    @Test
    fun `default preferences opt-in and topic subscription start false`() {
        val prefs = AppPreferences()
        assertFalse(prefs.updateNotificationsEnabled)
        assertFalse(prefs.fcmTopicSubscribed)
        assertFalse(prefs.pendingTopicUnsubscribe)
    }

    @Test
    fun `enabling with granted permission subscribes to app_updates and marks subscribed`() = runTest {
        val repo = FakePreferencesRepository()
        val topicManager = FakeTopicManager()
        val coordinator = NotificationPreferenceCoordinator(repo, topicManager)

        val outcome = coordinator.setUpdateNotificationsEnabled(
            enabled = true,
            systemNotificationsAllowed = true
        )

        assertEquals(NotificationToggleOutcome.ENABLED, outcome)
        assertEquals(1, topicManager.subscribeCount)
        assertTrue(repo.current.updateNotificationsEnabled)
        assertTrue(repo.current.fcmTopicSubscribed)
        assertFalse(repo.current.pendingTopicUnsubscribe)
    }

    @Test
    fun `enabling when system notifications blocked saves desire but does not subscribe`() = runTest {
        val repo = FakePreferencesRepository()
        val topicManager = FakeTopicManager()
        val coordinator = NotificationPreferenceCoordinator(repo, topicManager)

        val outcome = coordinator.setUpdateNotificationsEnabled(
            enabled = true,
            systemNotificationsAllowed = false
        )

        assertEquals(NotificationToggleOutcome.PERMISSION_OR_SYSTEM_BLOCKED, outcome)
        assertEquals(0, topicManager.subscribeCount)
        assertTrue(repo.current.updateNotificationsEnabled)
        assertFalse(repo.current.fcmTopicSubscribed)
    }

    @Test
    fun `enabling when offline preserves desired opt-in marks not subscribed and supports retry`() = runTest {
        val repo = FakePreferencesRepository()
        val topicManager = FakeTopicManager(
            nextSubscribeResult = TopicSyncResult.Failure("No internet")
        )
        val coordinator = NotificationPreferenceCoordinator(repo, topicManager)

        val failedOutcome = coordinator.setUpdateNotificationsEnabled(
            enabled = true,
            systemNotificationsAllowed = true
        )
        assertEquals(NotificationToggleOutcome.SYNC_FAILED, failedOutcome)
        assertTrue(repo.current.updateNotificationsEnabled)
        assertFalse(repo.current.fcmTopicSubscribed)

        // Retry after internet returns
        topicManager.nextSubscribeResult = TopicSyncResult.Success
        val retryOutcome = coordinator.reconcileWithSystemSettings(systemNotificationsAllowed = true)
        assertEquals(NotificationToggleOutcome.ENABLED, retryOutcome)
        assertTrue(repo.current.fcmTopicSubscribed)
    }

    @Test
    fun `disabling updates unsubscribes and clears both desired preference and topic subscription`() = runTest {
        val repo = FakePreferencesRepository(
            AppPreferences(updateNotificationsEnabled = true, fcmTopicSubscribed = true)
        )
        val topicManager = FakeTopicManager()
        val coordinator = NotificationPreferenceCoordinator(repo, topicManager)

        val outcome = coordinator.setUpdateNotificationsEnabled(
            enabled = false,
            systemNotificationsAllowed = true
        )

        assertEquals(NotificationToggleOutcome.DISABLED, outcome)
        assertEquals(1, topicManager.unsubscribeCount)
        assertFalse(repo.current.updateNotificationsEnabled)
        assertFalse(repo.current.fcmTopicSubscribed)
    }

    @Test
    fun `revoking OS permission unsubscribes topic without erasing user preference then restores when re-granted`() = runTest {
        val repo = FakePreferencesRepository(
            AppPreferences(
                language = AppLanguage.ENGLISH,
                themeMode = ThemeMode.LIGHT,
                updateNotificationsEnabled = true,
                fcmTopicSubscribed = true
            )
        )
        val topicManager = FakeTopicManager()
        val coordinator = NotificationPreferenceCoordinator(repo, topicManager)

        coordinator.reconcileWithSystemSettings(systemNotificationsAllowed = false)

        assertEquals(1, topicManager.unsubscribeCount)
        assertTrue(repo.current.updateNotificationsEnabled)
        assertFalse(repo.current.fcmTopicSubscribed)
        assertEquals(AppLanguage.ENGLISH, repo.current.language)
        assertEquals(ThemeMode.LIGHT, repo.current.themeMode)

        // User re-enables notifications in Android system settings
        val restored = coordinator.reconcileWithSystemSettings(systemNotificationsAllowed = true)
        assertEquals(NotificationToggleOutcome.ENABLED, restored)
        assertEquals(1, topicManager.subscribeCount)
        assertTrue(repo.current.fcmTopicSubscribed)
    }

    @Test
    fun `token refresh restores desired subscription only when user opted in and OS allows`() = runTest {
        val repo = FakePreferencesRepository(
            AppPreferences(updateNotificationsEnabled = true, fcmTopicSubscribed = false)
        )
        val topicManager = FakeTopicManager()
        val coordinator = NotificationPreferenceCoordinator(repo, topicManager)

        coordinator.onTokenRefresh(systemNotificationsAllowed = true)
        assertEquals(1, topicManager.subscribeCount)
        assertTrue(repo.current.fcmTopicSubscribed)

        // When user has opted out, token refresh must never subscribe
        val optedOutRepo = FakePreferencesRepository(AppPreferences(updateNotificationsEnabled = false))
        val optedOutManager = FakeTopicManager()
        NotificationPreferenceCoordinator(optedOutRepo, optedOutManager)
            .onTokenRefresh(systemNotificationsAllowed = true)
        assertEquals(0, optedOutManager.subscribeCount)
        assertEquals(1, optedOutManager.unsubscribeCount)
    }

    @Test
    fun `SettingsViewModel tracks failure and retry cleanly while preserving language and theme`() = runTest {
        val repo = FakePreferencesRepository(
            AppPreferences(language = AppLanguage.BANGLA, themeMode = ThemeMode.DARK)
        )
        val topicManager = FakeTopicManager(
            nextSubscribeResult = TopicSyncResult.Failure("Offline")
        )
        val vm = SettingsViewModel(preferencesDataStore = repo, topicManager = topicManager)

        vm.setUpdateNotificationsEnabled(enabled = true, systemNotificationsAllowed = true)
        assertEquals(NotificationFeedbackType.UNABLE_TO_ENABLE, vm.notificationFeedback.value)
        assertTrue(vm.lastSubscriptionFailed.value)
        assertFalse(repo.current.fcmTopicSubscribed)

        topicManager.nextSubscribeResult = TopicSyncResult.Success
        vm.retryUpdateNotificationSubscription(systemNotificationsAllowed = true)
        assertEquals(NotificationFeedbackType.ENABLED, vm.notificationFeedback.value)
        assertFalse(vm.lastSubscriptionFailed.value)
        assertTrue(repo.current.fcmTopicSubscribed)
        assertEquals(AppLanguage.BANGLA, repo.current.language)
        assertEquals(ThemeMode.DARK, repo.current.themeMode)
    }
}
