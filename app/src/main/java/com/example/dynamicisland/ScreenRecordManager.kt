package com.example.dynamicisland

import android.content.Context
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.Looper

/**
 * Tracks an app-owned screen-recording session and publishes island events.
 *
 * Platform limitation: Android does not expose whether another app (or the system quick-settings
 * tile) is screen recording. Only a recording started through this app's own MediaProjection flow
 * is reported here. The UI requests MediaProjection permission via
 * [MediaProjectionManager.createScreenCaptureIntent] before calling [start].
 */
class ScreenRecordManager(private val context: Context) {
    private var startTime = 0L
    private var recordingValue = false
    private val handler = Handler(Looper.getMainLooper())
    private var tick: Runnable? = null
    var enabled: Boolean = true
        private set

    val durationMs: Long
        get() = if (recordingValue) System.currentTimeMillis() - startTime else 0

    val recording: Boolean
        get() = recordingValue

    fun start(enabled: Boolean) {
        this.enabled = enabled
        if (!enabled) return
        recordingValue = true
        startTime = System.currentTimeMillis()
        publish("Screen recording", "Recording your screen", autoDismiss = false)
        startTick()
    }

    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
        if (!enabled) stop()
    }

    fun stop() {
        recordingValue = false
        stopTick()
        val duration = durationMs
        startTime = 0L
        EventManager.get().publish(IslandEvent.screenRecord("Screen recording stopped",
            "Captured ${format(duration)}", R.drawable.ic_record,
            mapOf("recording" to false, "duration" to duration), durationMs = 5000))
    }

    private fun publish(title: String, subtitle: String, autoDismiss: Boolean) {
        EventManager.get().publish(IslandEvent.screenRecord(title, subtitle, R.drawable.ic_record,
            mapOf("recording" to recordingValue, "duration" to durationMs), autoDismiss = autoDismiss))
    }

    private fun startTick() {
        stopTick()
        tick = Runnable {
            if (recordingValue) publish("Screen recording", "Recording your screen", autoDismiss = false)
            handler.postDelayed(tick!!, 1000)
        }
        handler.post(tick!!)
    }

    private fun stopTick() {
        tick?.let { handler.removeCallbacks(it) }
        tick = null
    }

    private fun format(ms: Long): String {
        val s = (ms / 1000) % 60
        val m = (ms / 60000) % 60
        return "$m:${String.format("%02d", s)}"
    }

    /** Returns the MediaProjectionManager so the UI can request capture permission. */
    fun projectionManager(): MediaProjectionManager =
        context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
}
