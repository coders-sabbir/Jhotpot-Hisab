package com.cavelen.jhotpothisab.notifications

object UpdateNotificationConstants {
    const val TOPIC_APP_UPDATES = "app_updates"
    const val CHANNEL_ID_APP_UPDATES = "app_updates_channel"

    const val KEY_OPEN_TARGET = "open_target"
    const val KEY_PLAY_STORE_URL = "play_store_url"
    const val KEY_UPDATE_URL = "update_url"
    const val KEY_URL = "url"

    const val KEY_TITLE_BN = "title_bn"
    const val KEY_BODY_BN = "body_bn"
    const val KEY_TITLE_EN = "title_en"
    const val KEY_BODY_EN = "body_en"

    const val TARGET_APP = "app"
    const val TARGET_PLAY_STORE = "play_store"

    const val EXTRA_NOTIFICATION_PLAY_STORE_URL = "com.cavelen.jhotpothisab.extra.PLAY_STORE_URL"
}

sealed interface NotificationTapAction {
    data object OpenApp : NotificationTapAction
    data class OpenPlayStore(val url: String) : NotificationTapAction
}

data class ParsedNotificationPayload(
    val title: String,
    val body: String,
    val tapAction: NotificationTapAction
)

sealed interface TopicSyncResult {
    data object Success : TopicSyncResult
    data object NotConfigured : TopicSyncResult
    data class Failure(val reason: String? = null) : TopicSyncResult
}

interface AppUpdateTopicManager {
    suspend fun subscribeToAppUpdates(): TopicSyncResult
    suspend fun unsubscribeFromAppUpdates(): TopicSyncResult
}
