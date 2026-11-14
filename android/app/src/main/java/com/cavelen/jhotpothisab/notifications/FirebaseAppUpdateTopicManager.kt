package com.cavelen.jhotpothisab.notifications

import android.content.Context
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

class FirebaseAppUpdateTopicManager(
    private val context: Context
) : AppUpdateTopicManager {

    override suspend fun subscribeToAppUpdates(): TopicSyncResult {
        if (!ensureFirebaseInitialized()) {
            return TopicSyncResult.NotConfigured
        }
        return executeTopicTask {
            FirebaseMessaging.getInstance()
                .subscribeToTopic(UpdateNotificationConstants.TOPIC_APP_UPDATES)
        }
    }

    override suspend fun unsubscribeFromAppUpdates(): TopicSyncResult {
        if (!ensureFirebaseInitialized()) {
            return TopicSyncResult.NotConfigured
        }
        return executeTopicTask {
            FirebaseMessaging.getInstance()
                .unsubscribeFromTopic(UpdateNotificationConstants.TOPIC_APP_UPDATES)
        }
    }

    private fun ensureFirebaseInitialized(): Boolean {
        return runCatching {
            if (FirebaseApp.getApps(context).isNotEmpty()) {
                true
            } else {
                FirebaseApp.initializeApp(context) != null &&
                    FirebaseApp.getApps(context).isNotEmpty()
            }
        }.getOrDefault(false)
    }

    private suspend fun executeTopicTask(
        taskProvider: () -> Task<Void>
    ): TopicSyncResult {
        val outcome = withTimeoutOrNull(TOPIC_SYNC_TIMEOUT_MS) {
            runCatching {
                awaitTask(taskProvider())
            }.getOrElse { error ->
                TopicSyncResult.Failure(error.localizedMessage)
            }
        }
        return outcome ?: TopicSyncResult.Failure("Timed out while contacting Firebase")
    }

    private suspend fun awaitTask(task: Task<Void>): TopicSyncResult {
        return suspendCancellableCoroutine { continuation ->
            task.addOnCompleteListener { completed ->
                if (!continuation.isActive) return@addOnCompleteListener
                if (completed.isSuccessful) {
                    continuation.resume(TopicSyncResult.Success)
                } else {
                    continuation.resume(
                        TopicSyncResult.Failure(completed.exception?.localizedMessage)
                    )
                }
            }
        }
    }

    private companion object {
        const val TOPIC_SYNC_TIMEOUT_MS = 10_000L
    }
}
