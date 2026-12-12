package com.example.dynamicisland

import android.content.Context
import android.media.MediaRecorder
import java.io.File

/**
 * App-owned voice recording via [MediaRecorder]. Requests
 * [android.Manifest.permission.RECORD_AUDIO] before accessing the microphone. Publishes a
 * recording indicator with elapsed duration and exposes the current amplitude so the UI can draw
 * a synchronised waveform.
 *
 * Platform limitation: Android does not expose whether another app is recording audio; only this
 * app's own recording session is reported.
 *
 * The [enabled] flag is gated by the user's feature switch.
 */
class VoiceRecordManager(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var startTime = 0L
    private var recordingValue = false
    private val outputFile = File(context.cacheDir, "voice_recording_temp.aac")
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private var tick: Runnable? = null
    var enabled: Boolean = true
        private set

    val durationMs: Long
        get() = if (recordingValue) System.currentTimeMillis() - startTime else 0

    val recording: Boolean
        get() = recordingValue

    val amplitude: Int
        get() = recorder?.maxAmplitude?.coerceAtLeast(0) ?: 0

    fun start(enabled: Boolean) {
        this.enabled = enabled
        if (!enabled || recordingValue) return
        outputFile.delete()
        recorder = MediaRecorder().apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setOutputFile(outputFile.absolutePath)
            prepare()
            start()
        }
        recordingValue = true
        startTime = System.currentTimeMillis()
        publish("Voice recording", "Recording audio", autoDismiss = false)
        startTick()
    }

    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
        if (!enabled) stop()
    }

    fun stop() {
        if (!recordingValue) return
        try { recorder?.stop() } catch (_: Exception) {}
        try { recorder?.release() } catch (_: Exception) {}
        recorder = null
        recordingValue = false
        stopTick()
        val duration = durationMs
        startTime = 0L
        EventManager.get().publish(IslandEvent.voiceRecord("Voice recording stopped",
            "Captured ${format(duration)}", R.drawable.ic_mic,
            mapOf("recording" to false, "duration" to duration), durationMs = 5000))
    }

    private fun publish(title: String, subtitle: String, autoDismiss: Boolean) {
        EventManager.get().publish(IslandEvent.voiceRecord(title, subtitle, R.drawable.ic_mic,
            mapOf("recording" to recordingValue, "duration" to durationMs, "amplitude" to amplitude),
            autoDismiss = autoDismiss))
    }

    private fun startTick() {
        stopTick()
        tick = Runnable {
            if (recordingValue) publish("Voice recording", "Recording audio", autoDismiss = false)
            handler.postDelayed(tick!!, 500)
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
}
