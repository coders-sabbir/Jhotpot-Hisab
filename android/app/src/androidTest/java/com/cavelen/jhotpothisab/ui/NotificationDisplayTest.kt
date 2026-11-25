package com.cavelen.jhotpothisab.ui

import android.app.NotificationManager
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.cavelen.jhotpothisab.JhotpotHisabApp
import com.cavelen.jhotpothisab.domain.model.AppLanguage
import com.cavelen.jhotpothisab.notifications.NotificationChannelManager
import com.cavelen.jhotpothisab.notifications.NotificationDisplayHelper
import com.cavelen.jhotpothisab.notifications.NotificationTapAction
import com.cavelen.jhotpothisab.notifications.ParsedNotificationPayload
import com.cavelen.jhotpothisab.notifications.UpdateNotificationConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationDisplayTest {
    @Test
    fun localTestPostsLocalizedNotificationOnUpdatesChannel() {
        val app = ApplicationProvider.getApplicationContext<JhotpotHisabApp>()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val originallyAllowed = NotificationChannelManager.hasNotificationPermission(app)
        val manager = app.getSystemService(NotificationManager::class.java)
        val id = "local-notification-test".hashCode() and 0x7FFFFFFF
        try {
            if (Build.VERSION.SDK_INT >= 33 && !originallyAllowed) {
                instrumentation.uiAutomation.grantRuntimePermission(app.packageName, "android.permission.POST_NOTIFICATIONS")
            }
            for ((language, title) in listOf(AppLanguage.BANGLA to "নোটিফিকেশন পরীক্ষা", AppLanguage.ENGLISH to "Check notifications")) {
                assertTrue(NotificationDisplayHelper.showUpdateNotification(app,
                    ParsedNotificationPayload(title, "Test body", NotificationTapAction.OpenApp),
                    language, "local-notification-test"))
                val notification = manager.activeNotifications.single { it.id == id }.notification
                assertEquals(title, notification.extras.getString("android.title"))
                assertEquals(UpdateNotificationConstants.CHANNEL_ID_APP_UPDATES, notification.channelId)
                if (Build.VERSION.SDK_INT >= 31) assertTrue(notification.contentIntent.isImmutable)
            }
        } finally {
            manager.cancel(id)
            if (Build.VERSION.SDK_INT >= 33 && !originallyAllowed) {
                instrumentation.uiAutomation.revokeRuntimePermission(app.packageName, "android.permission.POST_NOTIFICATIONS")
            }
        }
    }
}
