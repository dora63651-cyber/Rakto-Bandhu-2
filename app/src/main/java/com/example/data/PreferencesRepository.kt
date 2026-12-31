package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.raktBondhuPrefs by preferencesDataStore(name = "raktbondhu_preferences")

data class NotificationPreferences(
    val bloodRequests: Boolean = true,
    val donorResponses: Boolean = true,
    val statusChanges: Boolean = true,
    val emergencyAlerts: Boolean = true,
    val notices: Boolean = true,
    val events: Boolean = true,
    val volunteerAssignments: Boolean = true
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val ACTIVE_UID = stringPreferencesKey("active_local_uid")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val NOTIF_BLOOD = booleanPreferencesKey("notif_blood")
        val NOTIF_RESPONSE = booleanPreferencesKey("notif_response")
        val NOTIF_STATUS = booleanPreferencesKey("notif_status")
        val NOTIF_EMERGENCY = booleanPreferencesKey("notif_emergency")
        val NOTIF_NOTICE = booleanPreferencesKey("notif_notice")
        val NOTIF_EVENT = booleanPreferencesKey("notif_event")
        val NOTIF_VOLUNTEER = booleanPreferencesKey("notif_volunteer")
    }

    val languageFlow: Flow<AppLanguage> = context.raktBondhuPrefs.data.map { prefs ->
        if (prefs[Keys.LANGUAGE] == AppLanguage.ENGLISH.code) AppLanguage.ENGLISH else AppLanguage.BANGLA
    }

    val activeUidFlow: Flow<String?> = context.raktBondhuPrefs.data.map { prefs ->
        prefs[Keys.ACTIVE_UID]?.takeIf { it.isNotBlank() }
    }

    val darkModeFlow: Flow<Boolean> = context.raktBondhuPrefs.data.map { prefs ->
        prefs[Keys.DARK_MODE] ?: false
    }

    val notificationPrefsFlow: Flow<NotificationPreferences> = context.raktBondhuPrefs.data.map { prefs ->
        NotificationPreferences(
            bloodRequests = prefs[Keys.NOTIF_BLOOD] ?: true,
            donorResponses = prefs[Keys.NOTIF_RESPONSE] ?: true,
            statusChanges = prefs[Keys.NOTIF_STATUS] ?: true,
            emergencyAlerts = prefs[Keys.NOTIF_EMERGENCY] ?: true,
            notices = prefs[Keys.NOTIF_NOTICE] ?: true,
            events = prefs[Keys.NOTIF_EVENT] ?: true,
            volunteerAssignments = prefs[Keys.NOTIF_VOLUNTEER] ?: true
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.raktBondhuPrefs.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setActiveUid(uid: String?) {
        context.raktBondhuPrefs.edit {
            if (uid.isNullOrBlank()) it.remove(Keys.ACTIVE_UID)
            else it[Keys.ACTIVE_UID] = uid
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.raktBondhuPrefs.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun updateNotificationPrefs(prefs: NotificationPreferences) {
        context.raktBondhuPrefs.edit {
            it[Keys.NOTIF_BLOOD] = prefs.bloodRequests
            it[Keys.NOTIF_RESPONSE] = prefs.donorResponses
            it[Keys.NOTIF_STATUS] = prefs.statusChanges
            it[Keys.NOTIF_EMERGENCY] = prefs.emergencyAlerts
            it[Keys.NOTIF_NOTICE] = prefs.notices
            it[Keys.NOTIF_EVENT] = prefs.events
            it[Keys.NOTIF_VOLUNTEER] = prefs.volunteerAssignments
        }
    }
}
