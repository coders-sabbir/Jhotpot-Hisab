package com.cavelen.jhotpothisab.notifications

import com.cavelen.jhotpothisab.data.local.AppPreferencesRepository
import kotlinx.coroutines.flow.first

enum class NotificationToggleOutcome {
    ENABLED,
    DISABLED,
    PERMISSION_OR_SYSTEM_BLOCKED,
    FIREBASE_NOT_CONFIGURED,
    SYNC_FAILED
}

class NotificationPreferenceCoordinator(
    private val preferencesRepository: AppPreferencesRepository,
    private val topicManager: AppUpdateTopicManager
) {

    suspend fun setUpdateNotificationsEnabled(
        enabled: Boolean,
        systemNotificationsAllowed: Boolean
    ): NotificationToggleOutcome {
        if (!enabled) {
            preferencesRepository.setUpdateNotificationsEnabled(false)
            preferencesRepository.setFcmTopicSubscribed(false)
            return when (topicManager.unsubscribeFromAppUpdates()) {
                TopicSyncResult.Success,
                TopicSyncResult.NotConfigured -> {
                    preferencesRepository.setPendingTopicUnsubscribe(false)
                    NotificationToggleOutcome.DISABLED
                }
                is TopicSyncResult.Failure -> {
                    preferencesRepository.setPendingTopicUnsubscribe(true)
                    NotificationToggleOutcome.DISABLED
                }
            }
        }

        preferencesRepository.setUpdateNotificationsEnabled(true)

        if (!systemNotificationsAllowed) {
            preferencesRepository.setFcmTopicSubscribed(false)
            return NotificationToggleOutcome.PERMISSION_OR_SYSTEM_BLOCKED
        }

        return subscribeDesiredTopic()
    }

    suspend fun reconcileWithSystemSettings(systemNotificationsAllowed: Boolean): NotificationToggleOutcome? {
        val currentPrefs = preferencesRepository.preferencesFlow.first()
        return when {
            currentPrefs.updateNotificationsEnabled && !systemNotificationsAllowed -> {
                if (currentPrefs.fcmTopicSubscribed) {
                    val result = topicManager.unsubscribeFromAppUpdates()
                    preferencesRepository.setFcmTopicSubscribed(false)
                    preferencesRepository.setPendingTopicUnsubscribe(result is TopicSyncResult.Failure)
                }
                NotificationToggleOutcome.PERMISSION_OR_SYSTEM_BLOCKED
            }
            currentPrefs.updateNotificationsEnabled && systemNotificationsAllowed && !currentPrefs.fcmTopicSubscribed -> {
                subscribeDesiredTopic()
            }
            !currentPrefs.updateNotificationsEnabled && currentPrefs.pendingTopicUnsubscribe -> {
                val result = topicManager.unsubscribeFromAppUpdates()
                if (result !is TopicSyncResult.Failure) {
                    preferencesRepository.setPendingTopicUnsubscribe(false)
                }
                null
            }
            else -> null
        }
    }

    suspend fun onTokenRefresh(systemNotificationsAllowed: Boolean) {
        val currentPrefs = preferencesRepository.preferencesFlow.first()
        if (currentPrefs.updateNotificationsEnabled && systemNotificationsAllowed) {
            subscribeDesiredTopic()
        } else if (!currentPrefs.updateNotificationsEnabled) {
            val result = topicManager.unsubscribeFromAppUpdates()
            preferencesRepository.setFcmTopicSubscribed(false)
            if (result !is TopicSyncResult.Failure) {
                preferencesRepository.setPendingTopicUnsubscribe(false)
            }
        }
    }

    private suspend fun subscribeDesiredTopic(): NotificationToggleOutcome {
        return when (topicManager.subscribeToAppUpdates()) {
            TopicSyncResult.Success -> {
                preferencesRepository.setPendingTopicUnsubscribe(false)
                preferencesRepository.setFcmTopicSubscribed(true)
                NotificationToggleOutcome.ENABLED
            }
            TopicSyncResult.NotConfigured -> {
                preferencesRepository.setFcmTopicSubscribed(false)
                NotificationToggleOutcome.FIREBASE_NOT_CONFIGURED
            }
            is TopicSyncResult.Failure -> {
                preferencesRepository.setFcmTopicSubscribed(false)
                NotificationToggleOutcome.SYNC_FAILED
            }
        }
    }
}
