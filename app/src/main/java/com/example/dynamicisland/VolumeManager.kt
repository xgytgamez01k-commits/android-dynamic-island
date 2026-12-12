package com.example.dynamicisland

import android.content.Context
import android.media.AudioManager
import android.os.Build

/**
 * Mirrors real system volume via [AudioManager]. Publishes the current level on start and on
 * system volume changes. No special permission required.
 *
 * The [enabled] flag is gated by the user's feature switch.
 */
class VolumeManager(private val context: Context) {
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    var enabled: Boolean = true
        private set

    private val listener = AudioManager.OnVolumeChangedListener { _, _ ->
        if (enabled) publishCurrent()
    }
    private var registered = false

    fun start(enabled: Boolean) {
        this.enabled = enabled
        if (registered) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            audio.addOnVolumeChangedListener(listener)
        }
        registered = true
        publishCurrent()
    }

    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
        if (!enabled) {
            EventManager.get().dismiss("volume")
        } else if (!registered) {
            start(enabled)
        }
    }

    fun stop() {
        if (registered && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            audio.removeOnVolumeChangedListener(listener)
        }
        registered = false
        EventManager.get().dismiss("volume")
    }

    private fun publishCurrent() {
        if (!enabled) return
        val stream = AudioManager.STREAM_MUSIC
        val max = audio.getStreamMaxVolume(stream)
        val current = audio.getStreamVolume(stream)
        val muted = audio.isStreamMuted(stream)
        val level = if (max > 0) current * 100 / max else 0
        EventManager.get().publish(IslandEvent.volume(
            if (muted) "Volume muted" else "Volume",
            "$level%",
            if (muted) R.drawable.ic_volume_mute else R.drawable.ic_volume,
            mapOf("level" to level, "max" to max, "muted" to muted)
        ))
    }
}
