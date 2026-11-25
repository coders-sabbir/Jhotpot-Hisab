package com.cavelen.jhotpothisab.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.cavelen.jhotpothisab.domain.model.BillCurrency
import com.cavelen.jhotpothisab.domain.model.AppLanguage
import com.cavelen.jhotpothisab.domain.model.AppPreferences
import com.cavelen.jhotpothisab.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "smart_hisab_prefs")

interface AppPreferencesRepository {
    val preferencesFlow: Flow<AppPreferences>
    suspend fun setLanguage(language: AppLanguage)
    suspend fun setCurrency(currency: BillCurrency)
    suspend fun setThemeMode(themeMode: ThemeMode)
    suspend fun setUpdateNotificationsEnabled(enabled: Boolean)
    suspend fun setFcmTopicSubscribed(subscribed: Boolean)
    suspend fun setPendingTopicUnsubscribe(pending: Boolean)
    suspend fun setNotificationPermissionAsked(asked: Boolean)
    suspend fun setShopProfile(name: String, phone: String)
}

class PreferencesDataStore(private val context: Context) : AppPreferencesRepository {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME = stringPreferencesKey("theme")
        val CURRENCY = stringPreferencesKey("currency")
        val UPDATE_NOTIFICATIONS = booleanPreferencesKey("update_notifications_enabled")
        val LEGACY_APP_UPDATE_NOTIFICATIONS = booleanPreferencesKey("app_update_notifications_enabled")
        val FCM_TOPIC_SUBSCRIBED = booleanPreferencesKey("fcm_topic_subscribed")
        val PENDING_TOPIC_UNSUBSCRIBE = booleanPreferencesKey("pending_topic_unsubscribe")
        val NOTIFICATION_PERMISSION_ASKED = booleanPreferencesKey("notification_permission_asked")
        val SHOP_NAME = stringPreferencesKey("shop_name")
        val SHOP_PHONE = stringPreferencesKey("shop_phone")
    }

    override val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        val language = when (prefs[Keys.LANGUAGE]) {
            AppLanguage.ENGLISH.code -> AppLanguage.ENGLISH
            else -> AppLanguage.BANGLA
        }
        val themeMode = when (prefs[Keys.THEME]) {
            ThemeMode.LIGHT.name -> ThemeMode.LIGHT
            ThemeMode.SYSTEM.name -> ThemeMode.SYSTEM
            else -> ThemeMode.DARK
        }
        val desiredNotifications = prefs[Keys.UPDATE_NOTIFICATIONS]
            ?: prefs[Keys.LEGACY_APP_UPDATE_NOTIFICATIONS]
            ?: false
        AppPreferences(
            language = language,
            themeMode = themeMode,
            currency = BillCurrency.entries.firstOrNull { it.name == prefs[Keys.CURRENCY] } ?: BillCurrency.BDT,
            updateNotificationsEnabled = desiredNotifications,
            fcmTopicSubscribed = prefs[Keys.FCM_TOPIC_SUBSCRIBED] ?: false,
            pendingTopicUnsubscribe = prefs[Keys.PENDING_TOPIC_UNSUBSCRIBE] ?: false,
            notificationPermissionAsked = prefs[Keys.NOTIFICATION_PERMISSION_ASKED] ?: false,
            shopName = prefs[Keys.SHOP_NAME].orEmpty(),
            shopPhone = prefs[Keys.SHOP_PHONE].orEmpty()
        )
    }

    override suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
        }
    }

    override suspend fun setCurrency(currency: BillCurrency) {
        context.dataStore.edit { it[Keys.CURRENCY] = currency.name }
    }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME] = themeMode.name
        }
    }

    override suspend fun setUpdateNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.UPDATE_NOTIFICATIONS] = enabled
            prefs.remove(Keys.LEGACY_APP_UPDATE_NOTIFICATIONS)
        }
    }

    override suspend fun setFcmTopicSubscribed(subscribed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.FCM_TOPIC_SUBSCRIBED] = subscribed
        }
    }

    override suspend fun setPendingTopicUnsubscribe(pending: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PENDING_TOPIC_UNSUBSCRIBE] = pending
        }
    }

    override suspend fun setShopProfile(name: String, phone: String) {
        context.dataStore.edit { prefs ->
            val cleanName = name.trim().replace(Regex("\\s+"), " ")
            val cleanPhone = phone.trim()
            if (cleanName.isEmpty()) prefs.remove(Keys.SHOP_NAME) else prefs[Keys.SHOP_NAME] = cleanName
            if (cleanPhone.isEmpty()) prefs.remove(Keys.SHOP_PHONE) else prefs[Keys.SHOP_PHONE] = cleanPhone
        }
    }

    override suspend fun setNotificationPermissionAsked(asked: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NOTIFICATION_PERMISSION_ASKED] = asked
        }
    }
}
