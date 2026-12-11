package com.example.dynamicisland

/**
 * Tracks an app-owned screen-recording session and publishes island events.
 *
 * Platform limitation: Android does not expose whether another app (or the system quick
 * settings) is screen recording. Only a recording started through this app's own
 * MediaProjection flow is reported here.
 */
class ScreenRecordManager {
    private var startTime = 0L
    private var recordingValue = false

    val durationMs: Long
        get() = if (recordingValue) System.currentTimeMillis() - startTime else 0

    val recording: Boolean
        get() = recordingValue

    fun start() {
        recordingValue = true
        startTime = System.currentTimeMillis()
        publish("Screen recording", "Recording your screen", autoDismiss = false)
    }

    fun stop() {
        recordingValue = false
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

    private fun format(ms: Long): String {
        val s = (ms / 1000) % 60
        val m = (ms / 60000) % 60
        return "$m:${String.format("%02d", s)}"
    }
}
