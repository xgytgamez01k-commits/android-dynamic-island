package com.example.dynamicisland

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect

/**
 * Holds the live feature managers so both the overlay service and the companion UI can drive
 * the same sessions (music playback, recording, timers, ...) without creating duplicates.
 *
 * Each manager exposes an [enabled] flag that is synchronized with the user's feature switch in
 * SettingsRepo. Turning a feature OFF prevents its events from appearing; turning it ON restores
 * behaviour.
 */
object IslandFeatureController {
    @Volatile private var charging: ChargingManager? = null
    @Volatile private var volume: VolumeManager? = null
    private var calls: CallManager? = null
    @Volatile private var music: MusicManager? = null
    @Volatile private var voice: VoiceRecordManager? = null
    @Volatile private var screen: ScreenRecordManager? = null
    @Volatile private var timer: TimerManager? = null
    @Volatile private var started = false

    fun startPassive(context: Context, scope: CoroutineScope) {
        if (started) return
        charging = ChargingManager(context)
        volume = VolumeManager(context)
        calls = CallManager(context)
        music = MusicManager(context)
        voice = VoiceRecordManager(context)
        screen = ScreenRecordManager(context)
        timer = TimerManager()

        // Read persisted settings and apply them to each manager.
        scope.launch {
            SettingsRepo.musicEnabled.collect { music?.setEnabled(it) }
            SettingsRepo.callsEnabled.collect { calls?.setEnabled(it) }
            SettingsRepo.chargingEnabled.collect { charging?.setEnabled(it) }
            SettingsRepo.volumeEnabled.collect { volume?.setEnabled(it) }
            SettingsRepo.screenRecordEnabled.collect { screen?.setEnabled(it) }
            SettingsRepo.voiceRecordEnabled.collect { voice?.setEnabled(it) }
            SettingsRepo.timersEnabled.collect { timer?.setEnabled(it) }
            SettingsRepo.notificationsEnabled.collect { /* NotificationListener is a system service; handled via its own enabled flag */ }
        }

        started = true
    }

    fun stopPassive() {
        voice?.stop()
        screen?.stop()
        timer?.stopTimer()
        timer?.stopStopwatch()
        music?.stop()
        calls?.stop()
        volume?.stop()
        charging?.stop()
        voice = null; screen = null; timer = null; music = null
        calls = null; volume = null; charging = null
        started = false
        EventManager.get().dismissAll()
    }

    fun getMusic(): MusicManager? = music
    fun getCalls(): CallManager? = calls
    fun getCharging(): ChargingManager? = charging
    fun getVolume(): VolumeManager? = volume
    fun getVoice(): VoiceRecordManager? = voice
    fun getScreen(): ScreenRecordManager? = screen
    fun getTimer(): TimerManager? = timer
    val isStarted: Boolean get() = started
}
