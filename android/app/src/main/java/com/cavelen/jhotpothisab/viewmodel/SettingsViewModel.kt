package com.cavelen.jhotpothisab.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cavelen.jhotpothisab.domain.model.BillCurrency
import com.cavelen.jhotpothisab.data.local.AppPreferencesRepository
import com.cavelen.jhotpothisab.domain.model.AppLanguage
import com.cavelen.jhotpothisab.domain.model.AppPreferences
import com.cavelen.jhotpothisab.domain.model.ThemeMode
import com.cavelen.jhotpothisab.notifications.AppUpdateTopicManager
import com.cavelen.jhotpothisab.notifications.NotificationPreferenceCoordinator
import com.cavelen.jhotpothisab.notifications.NotificationToggleOutcome
import com.cavelen.jhotpothisab.notifications.TopicSyncResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class NotificationFeedbackType {
    ENABLED,
    DISABLED,
    PERMISSION_REQUIRED,
    FIREBASE_NOT_CONFIGURED,
    UNABLE_TO_ENABLE
}

private object NoOpTopicManager : AppUpdateTopicManager {
    override suspend fun subscribeToAppUpdates(): TopicSyncResult = TopicSyncResult.NotConfigured
    override suspend fun unsubscribeFromAppUpdates(): TopicSyncResult = TopicSyncResult.NotConfigured
}

class SettingsViewModel(
    private val preferencesDataStore: AppPreferencesRepository,
    topicManager: AppUpdateTopicManager = NoOpTopicManager
) : ViewModel() {

    private val notificationCoordinator = NotificationPreferenceCoordinator(
        preferencesRepository = preferencesDataStore,
        topicManager = topicManager
    )

    val preferences: StateFlow<AppPreferences?> = preferencesDataStore.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    private val _isSyncingNotificationPref = MutableStateFlow(false)
    val isSyncingNotificationPref: StateFlow<Boolean> = _isSyncingNotificationPref.asStateFlow()

    private val _lastSubscriptionFailed = MutableStateFlow(false)
    val lastSubscriptionFailed: StateFlow<Boolean> = _lastSubscriptionFailed.asStateFlow()

    private val _notificationFeedback = MutableStateFlow<NotificationFeedbackType?>(null)
    val notificationFeedback: StateFlow<NotificationFeedbackType?> = _notificationFeedback.asStateFlow()

    fun setShopProfile(name: String, phone: String) {
        viewModelScope.launch {
            preferencesDataStore.setShopProfile(name, phone)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            preferencesDataStore.setLanguage(language)
        }
    }

    fun setCurrency(currency: BillCurrency) {
        viewModelScope.launch { preferencesDataStore.setCurrency(currency) }
    }

    fun setThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch {
            preferencesDataStore.setThemeMode(themeMode)
        }
    }

    fun setUpdateNotificationsEnabled(
        enabled: Boolean,
        systemNotificationsAllowed: Boolean
    ) {
        if (_isSyncingNotificationPref.value) return
        viewModelScope.launch {
            _isSyncingNotificationPref.value = true
            try {
                val outcome = notificationCoordinator.setUpdateNotificationsEnabled(
                    enabled = enabled,
                    systemNotificationsAllowed = systemNotificationsAllowed
                )
                applyOutcome(outcome)
            } finally {
                _isSyncingNotificationPref.value = false
            }
        }
    }

    fun retryUpdateNotificationSubscription(systemNotificationsAllowed: Boolean) {
        setUpdateNotificationsEnabled(
            enabled = true,
            systemNotificationsAllowed = systemNotificationsAllowed
        )
    }

    fun syncNotificationStateWithSystem(systemNotificationsAllowed: Boolean) {
        viewModelScope.launch {
            val outcome = notificationCoordinator.reconcileWithSystemSettings(systemNotificationsAllowed)
            if (outcome == NotificationToggleOutcome.ENABLED) {
                _lastSubscriptionFailed.value = false
            } else if (outcome == NotificationToggleOutcome.SYNC_FAILED) {
                _lastSubscriptionFailed.value = true
            }
        }
    }

    fun markNotificationPermissionAsked() {
        viewModelScope.launch {
            preferencesDataStore.setNotificationPermissionAsked(true)
        }
    }

    fun onNotificationPermissionDenied() {
        viewModelScope.launch {
            preferencesDataStore.setNotificationPermissionAsked(true)
            preferencesDataStore.setFcmTopicSubscribed(false)
            _lastSubscriptionFailed.value = false
            _notificationFeedback.value = NotificationFeedbackType.PERMISSION_REQUIRED
        }
    }

    fun consumeNotificationFeedback() {
        _notificationFeedback.value = null
    }

    private fun applyOutcome(outcome: NotificationToggleOutcome) {
        when (outcome) {
            NotificationToggleOutcome.ENABLED -> {
                _lastSubscriptionFailed.value = false
                _notificationFeedback.value = NotificationFeedbackType.ENABLED
            }
            NotificationToggleOutcome.DISABLED -> {
                _lastSubscriptionFailed.value = false
                _notificationFeedback.value = NotificationFeedbackType.DISABLED
            }
            NotificationToggleOutcome.PERMISSION_OR_SYSTEM_BLOCKED -> {
                _lastSubscriptionFailed.value = false
                _notificationFeedback.value = NotificationFeedbackType.PERMISSION_REQUIRED
            }
            NotificationToggleOutcome.FIREBASE_NOT_CONFIGURED -> {
                _lastSubscriptionFailed.value = true
                _notificationFeedback.value = NotificationFeedbackType.FIREBASE_NOT_CONFIGURED
            }
            NotificationToggleOutcome.SYNC_FAILED -> {
                _lastSubscriptionFailed.value = true
                _notificationFeedback.value = NotificationFeedbackType.UNABLE_TO_ENABLE
            }
        }
    }
}
