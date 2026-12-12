package com.example.dynamicisland

import android.content.Context
import androidx.datastore.preferences.core.BooleanPreferencesKey
import androidx.datastore.preferences.core.StringPreferencesKey
import androidx.datastore.preferences.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.updateAndGetFlow
import kotlinx.coroutines.launch

/** Single source of truth for all Dynamic Island settings. Persisted via DataStore. */
object SettingsRepo {
    private const val DATASTORE_NAME = "dynamic_island_settings"

    // Keys
    private val islandEnabledKey = BooleanPreferencesKey("island_enabled")
    private val overlayShownKey = BooleanPreferencesKey("overlay_shown")
    private val musicEnabledKey = BooleanPreferencesKey("music_enabled")
    private val callsEnabledKey = BooleanPreferencesKey("calls_enabled")
    private val chargingEnabledKey = BooleanPreferencesKey("charging_enabled")
    private val volumeEnabledKey = BooleanPreferencesKey("volume_enabled")
    private val screenRecordEnabledKey = BooleanPreferencesKey("screen_record_enabled")
    private val voiceRecordEnabledKey = BooleanPreferencesKey("voice_record_enabled")
    private val notificationsEnabledKey = BooleanPreferencesKey("notifications_enabled")
    private val timersEnabledKey = BooleanPreferencesKey("timers_enabled")
    private val animationsEnabledKey = BooleanPreferencesKey("animations_enabled")
    private val islandSizeKey = StringPreferencesKey("island_size")
    private val islandPositionKey = StringPreferencesKey("island_position")

    @Volatile private var instance: DataStore<androidx.datastore.preferences.core.Preferences>? = null

    fun init(context: Context) {
        if (instance == null) {
            instance = context.preferencesDataStore(DATASTORE_NAME)
        }
    }

    private val store: DataStore<androidx.datastore.preferences.core.Preferences>
        get() = instance ?: throw IllegalStateException("SettingsRepo.init(context) must be called first")

    // ---- boolean settings ----
    val islandEnabled: Flow<Boolean> = booleanFlow(islandEnabledKey, true)
    val overlayShown: Flow<Boolean> = booleanFlow(overlayShownKey, false)
    val musicEnabled: Flow<Boolean> = booleanFlow(musicEnabledKey, true)
    val callsEnabled: Flow<Boolean> = booleanFlow(callsEnabledKey, true)
    val chargingEnabled: Flow<Boolean> = booleanFlow(chargingEnabledKey, true)
    val volumeEnabled: Flow<Boolean> = booleanFlow(volumeEnabledKey, true)
    val screenRecordEnabled: Flow<Boolean> = booleanFlow(screenRecordEnabledKey, true)
    val voiceRecordEnabled: Flow<Boolean> = booleanFlow(voiceRecordEnabledKey, true)
    val notificationsEnabled: Flow<Boolean> = booleanFlow(notificationsEnabledKey, true)
    val timersEnabled: Flow<Boolean> = booleanFlow(timersEnabledKey, true)
    val animationsEnabled: Flow<Boolean> = booleanFlow(animationsEnabledKey, true)

    // ---- string settings ----
    val islandSize: Flow<String> = stringFlow(islandSizeKey, "normal")
    val islandPosition: Flow<String> = stringFlow(islandPositionKey, "top_center")

    // ---- writes ----
    fun setIslandEnabled(value: Boolean) = updateBoolean(islandEnabledKey, value)
    fun setOverlayShown(value: Boolean) = updateBoolean(overlayShownKey, value)
    fun setMusicEnabled(value: Boolean) = updateBoolean(musicEnabledKey, value)
    fun setCallsEnabled(value: Boolean) = updateBoolean(callsEnabledKey, value)
    fun setChargingEnabled(value: Boolean) = updateBoolean(chargingEnabledKey, value)
    fun setVolumeEnabled(value: Boolean) = updateBoolean(volumeEnabledKey, value)
    fun setScreenRecordEnabled(value: Boolean) = updateBoolean(screenRecordEnabledKey, value)
    fun setVoiceRecordEnabled(value: Boolean) = updateBoolean(voiceRecordEnabledKey, value)
    fun setNotificationsEnabled(value: Boolean) = updateBoolean(notificationsEnabledKey, value)
    fun setTimersEnabled(value: Boolean) = updateBoolean(timersEnabledKey, value)
    fun setAnimationsEnabled(value: Boolean) = updateBoolean(animationsEnabledKey, value)
    fun setIslandSize(value: String) = updateString(islandSizeKey, value)
    fun setIslandPosition(value: String) = updateString(islandPositionKey, value)

    /** All current settings as a snapshot (useful for diagnostics). */
    suspend fun allSettings(): Map<String, Any> {
        val data = store.data.first()
        return mapOf(
            "islandEnabled" to data[islandEnabledKey] ?: true,
            "overlayShown" to data[overlayShownKey] ?: false,
            "musicEnabled" to data[musicEnabledKey] ?: true,
            "callsEnabled" to data[callsEnabledKey] ?: true,
            "chargingEnabled" to data[chargingEnabledKey] ?: true,
            "volumeEnabled" to data[volumeEnabledKey] ?: true,
            "screenRecordEnabled" to data[screenRecordEnabledKey] ?: true,
            "voiceRecordEnabled" to data[voiceRecordEnabledKey] ?: true,
            "notificationsEnabled" to data[notificationsEnabledKey] ?: true,
            "timersEnabled" to data[timersEnabledKey] ?: true,
            "animationsEnabled" to data[animationsEnabledKey] ?: true,
            "islandSize" to data[islandSizeKey] ?: "normal",
            "islandPosition" to data[islandPositionKey] ?: "top_center",
        )
    }

    // ---- internals ----
    private fun booleanFlow(key: BooleanPreferencesKey, default: Boolean): Flow<Boolean> =
        store.data.map { it[key] ?: default }.distinctUntilChanged()

    private fun stringFlow(key: StringPreferencesKey, default: String): Flow<String> =
        store.data.map { it[key] ?: default }.distinctUntilChanged()

    private fun updateBoolean(key: BooleanPreferencesKey, value: Boolean) {
        store.edit { it[key] = value }
    }

    private fun updateString(key: StringPreferencesKey, value: String) {
        store.edit { it[key] = value }
    }
}
