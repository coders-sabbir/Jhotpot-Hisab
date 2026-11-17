package com.cavelen.jhotpothisab.notifications

import android.util.Log
import com.cavelen.jhotpothisab.JhotpotHisabApp
import com.cavelen.jhotpothisab.R
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

class JhotpotFirebaseMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "FCM registration token refreshed")
        val app = application as? JhotpotHisabApp ?: return
        serviceScope.launch {
            runCatching {
                app.notificationPreferenceCoordinator.onTokenRefresh(
                    systemNotificationsAllowed = NotificationChannelManager.areAppNotificationsEnabled(
                        this@JhotpotFirebaseMessagingService
                    )
                )
            }.onFailure {
                Log.w(TAG, "Unable to reconcile topic subscription on token refresh")
            }
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        runCatching {
            val app = application as? JhotpotHisabApp ?: return
            val prefs = runBlocking {
                withTimeoutOrNull(PREFS_READ_TIMEOUT_MS) {
                    app.preferencesDataStore.preferencesFlow.first()
                }
            } ?: return

            if (!prefs.updateNotificationsEnabled) {
                return
            }
            if (!NotificationChannelManager.areAppNotificationsEnabled(this)) {
                return
            }

            val localizedContext = NotificationChannelManager.createLocalizedContext(
                base = this,
                language = prefs.language
            )

            val parsed = NotificationPayloadParser.parseMessage(
                notificationTitle = remoteMessage.notification?.title,
                notificationBody = remoteMessage.notification?.body,
                data = remoteMessage.data,
                language = prefs.language,
                defaultTitle = localizedContext.getString(R.string.notification_default_title),
                defaultBody = localizedContext.getString(R.string.notification_default_body)
            )

            NotificationDisplayHelper.showUpdateNotification(
                context = this,
                payload = parsed,
                language = prefs.language,
                messageId = remoteMessage.messageId
            )
        }.onFailure {
            Log.w(TAG, "Failed to process incoming FCM message")
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private companion object {
        const val TAG = "JhotpotFcmService"
        const val PREFS_READ_TIMEOUT_MS = 3_000L
    }
}
