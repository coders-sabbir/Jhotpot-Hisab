package com.cavelen.jhotpothisab

import android.app.Application
import com.cavelen.jhotpothisab.data.local.JhotpotHisabDatabase
import com.cavelen.jhotpothisab.data.local.PreferencesDataStore
import com.cavelen.jhotpothisab.data.repository.BillRepository
import com.cavelen.jhotpothisab.notifications.AppUpdateTopicManager
import com.cavelen.jhotpothisab.notifications.FirebaseAppUpdateTopicManager
import com.cavelen.jhotpothisab.notifications.NotificationChannelManager
import com.cavelen.jhotpothisab.notifications.NotificationPreferenceCoordinator

class JhotpotHisabApp : Application() {
    val database: JhotpotHisabDatabase by lazy {
        JhotpotHisabDatabase.getInstance(this)
    }

    val billRepository: BillRepository by lazy {
        BillRepository(database.billDao())
    }

    val preferencesDataStore: PreferencesDataStore by lazy {
        PreferencesDataStore(this)
    }

    val appUpdateTopicManager: AppUpdateTopicManager by lazy {
        FirebaseAppUpdateTopicManager(this)
    }

    val notificationPreferenceCoordinator: NotificationPreferenceCoordinator by lazy {
        NotificationPreferenceCoordinator(
            preferencesRepository = preferencesDataStore,
            topicManager = appUpdateTopicManager
        )
    }

    override fun onCreate() {
        super.onCreate()
        runCatching {
            NotificationChannelManager.ensureAppUpdatesChannel(this)
        }
    }
}
