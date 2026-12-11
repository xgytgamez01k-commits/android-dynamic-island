package com.example.dynamicisland

import android.content.Context
import android.media.AudioManager

/**
 * Mirrors real system volume via [AudioManager]. Publishes the current level on start.
 * No special permission required. Volume-change polling is intentionally avoided to save battery.
 */
class VolumeManager(private val context: Context) {
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun start() {
        publishCurrent()
    }

    fun stop() {
        EventManager.get().dismiss("volume")
    }

    private fun publishCurrent() {
        val stream = AudioManager.STREAM_MUSIC
        val max = audio.getStreamMaxVolume(stream)
        val current = audio.getStreamVolume(stream)
        val level = if (max > 0) current * 100 / max else 0
        EventManager.get().publish(IslandEvent.volume(
            "Volume",
            "$level%",
            R.drawable.ic_volume,
            mapOf("level" to level, "max" to max))
        )
    }
}
