package com.cavelen.jhotpothisab.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import com.cavelen.jhotpothisab.R
import com.cavelen.jhotpothisab.domain.model.AppLanguage
import com.cavelen.jhotpothisab.notifications.NotificationDisplayHelper
import com.cavelen.jhotpothisab.notifications.NotificationTapAction
import com.cavelen.jhotpothisab.notifications.ParsedNotificationPayload
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Composable
internal fun NotificationDiagnosticsDialog(language: AppLanguage, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.notification_diagnostics)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.notification_diagnostics_help))
                TextButton(
                    modifier = Modifier.testTag("notification_test_local"),
                    onClick = {
                        val posted = NotificationDisplayHelper.showUpdateNotification(
                            context,
                            ParsedNotificationPayload(
                                context.getString(R.string.notification_diagnostics),
                                context.getString(R.string.notification_test_body),
                                NotificationTapAction.OpenApp
                            ),
                            language,
                            messageId = "local-notification-test"
                        )
                        result = context.getString(
                            if (posted) R.string.notification_test_posted else R.string.notification_test_blocked
                        )
                    }
                ) { Text(stringResource(R.string.notification_test_local)) }
                TextButton(enabled = !busy, onClick = {
                    busy = true
                    result = null
                    scope.launch {
                        try {
                            val token = withTimeoutOrNull(20_000) {
                                checkNotNull(FirebaseApp.initializeApp(context))
                                suspendCancellableCoroutine<String> { continuation ->
                                    FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                                        if (continuation.isActive) {
                                            if (task.isSuccessful) continuation.resume(task.result)
                                            else continuation.resumeWithException(
                                                task.exception ?: IllegalStateException("TOKEN_UNAVAILABLE")
                                            )
                                        }
                                    }
                                }
                            }
                            if (token == null) {
                                result = context.getString(R.string.notification_token_error,
                                    context.getString(R.string.notification_token_timeout))
                            } else {
                                context.getSystemService(ClipboardManager::class.java)
                                    .setPrimaryClip(ClipData.newPlainText("Firebase token", token))
                                result = context.getString(R.string.notification_token_copied)
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            result = context.getString(R.string.notification_token_error,
                                e.cause?.message ?: e.message ?: e.javaClass.simpleName)
                        } finally {
                            busy = false
                        }
                    }
                }) {
                    Text(stringResource(if (busy) R.string.notification_checking else R.string.notification_copy_token))
                }
                result?.let { Text(it) }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.notification_close)) }
        }
    )
}
