package com.example.dynamicisland

import android.content.Context

/**
 * Holds the live feature managers so both the overlay service and the companion UI can drive
 * the same sessions (music playback, recording, timers, ...) without creating duplicates.
 */
object IslandFeatureController {
    @Volatile private var charging: ChargingManager? = null
    @Volatile private var volume: VolumeManager? = null
    @Volatile private var calls: CallManager? = null
    @Volatile private var music: MusicManager? = null
    @Volatile private var voice: VoiceRecordManager? = null
    @Volatile private var screen: ScreenRecordManager? = null
    @Volatile private var timer: TimerManager? = null
    @Volatile private var started = false

    fun startPassive(context: Context) {
        if (started) return
        charging = ChargingManager(context).also { it.start() }
        volume = VolumeManager(context).also { it.start() }
        calls = CallManager(context).also { it.start() }
        music = MusicManager(context).also { it.start() }
        voice = VoiceRecordManager(context)
        screen = ScreenRecordManager()
        timer = TimerManager()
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
        voice = null
        screen = null
        timer = null
        music = null
        calls = null
        volume = null
        charging = null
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
