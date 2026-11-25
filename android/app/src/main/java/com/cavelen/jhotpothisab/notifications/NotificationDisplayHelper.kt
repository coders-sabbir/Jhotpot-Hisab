package com.cavelen.jhotpothisab.notifications

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.cavelen.jhotpothisab.MainActivity
import com.cavelen.jhotpothisab.R
import com.cavelen.jhotpothisab.domain.model.AppLanguage

object NotificationDisplayHelper {

    @SuppressLint("MissingPermission")
    fun showUpdateNotification(
        context: Context,
        payload: ParsedNotificationPayload,
        language: AppLanguage,
        messageId: String? = null
    ): Boolean {
        if (!NotificationChannelManager.areAppNotificationsEnabled(context)) return false

        NotificationChannelManager.ensureAppUpdatesChannel(context, language)
        val localizedContext = NotificationChannelManager.createLocalizedContext(context, language)

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (payload.tapAction is NotificationTapAction.OpenPlayStore) {
                putExtra(
                    UpdateNotificationConstants.EXTRA_NOTIFICATION_PLAY_STORE_URL,
                    payload.tapAction.url
                )
            }
        }

        val notificationId = ((messageId?.hashCode()
            ?: System.currentTimeMillis().toInt()) and 0x7FFFFFFF)

        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val largeIcon = runCatching {
            BitmapFactory.decodeResource(localizedContext.resources, R.drawable.jhotpot_hisab_logo)
        }.getOrNull()

        val builder = NotificationCompat.Builder(
            localizedContext,
            UpdateNotificationConstants.CHANNEL_ID_APP_UPDATES
        )
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(localizedContext, R.color.notification_accent))
            .setContentTitle(payload.title)
            .setContentText(payload.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(payload.body))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)

        if (largeIcon != null) {
            builder.setLargeIcon(largeIcon)
        }

        return runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        }.getOrDefault(false)
    }
}
