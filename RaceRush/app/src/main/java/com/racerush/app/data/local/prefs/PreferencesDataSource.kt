package com.racerush.app.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.racerush.app.domain.model.AppSettings
import com.racerush.app.domain.model.ControlMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "racerush_prefs")

/** Preferencias persistentes con Jetpack DataStore: sesión activa y ajustes del juego. */
class PreferencesDataSource(context: Context) {

    private val store = context.applicationContext.dataStore

    val sessionUserId: Flow<Long?> = store.data.map { it[KEY_SESSION] }

    suspend fun currentSessionUserId(): Long? = sessionUserId.first()

    suspend fun setSession(userId: Long?) {
        store.edit { prefs -> if (userId == null) prefs.remove(KEY_SESSION) else prefs[KEY_SESSION] = userId }
    }

    val settings: Flow<AppSettings> = store.data.map { p ->
        AppSettings(
            soundEnabled = p[KEY_SOUND] ?: true,
            vibrationEnabled = p[KEY_VIBRATION] ?: true,
            controlMode = runCatching { ControlMode.valueOf(p[KEY_CONTROL] ?: "") }.getOrDefault(ControlMode.BUTTONS),
            tutorialSeen = p[KEY_TUTORIAL] ?: false
        )
    }

    suspend fun saveSettings(s: AppSettings) {
        store.edit { p ->
            p[KEY_SOUND] = s.soundEnabled
            p[KEY_VIBRATION] = s.vibrationEnabled
            p[KEY_CONTROL] = s.controlMode.name
            p[KEY_TUTORIAL] = s.tutorialSeen
        }
    }

    private companion object {
        val KEY_SESSION = longPreferencesKey("session_user_id")
        val KEY_SOUND = booleanPreferencesKey("sound")
        val KEY_VIBRATION = booleanPreferencesKey("vibration")
        val KEY_CONTROL = stringPreferencesKey("control_mode")
        val KEY_TUTORIAL = booleanPreferencesKey("tutorial_seen")
    }
}
