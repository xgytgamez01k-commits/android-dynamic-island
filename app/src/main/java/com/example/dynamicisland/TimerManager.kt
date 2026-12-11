package com.example.dynamicisland

import android.os.Handler
import android.os.Looper

/**
 * App-owned countdown timer / stopwatch. Publishes timer events and keeps the island
 * updated every second using a handler (not UI animation timers, so it stays accurate).
 */
class TimerManager {
    private val handler = Handler(Looper.getMainLooper())
    private var endTime = 0L
    private var tick: Runnable? = null
    private var stopwatchStart = 0L
    private var stopwatchRunning = false

    fun startTimer(durationMs: Long, label: String = "Timer") {
        stopTimer()
        endTime = System.currentTimeMillis() + durationMs
        publishRemaining(label, durationMs)
        startTick()
    }

    private fun publishRemaining(label: String, remaining: Long) {
        val done = remaining <= 0
        EventManager.get().publish(IslandEvent.timer(
            label, formatTime(remaining), R.drawable.ic_timer,
            mapOf("remaining" to remaining, "done" to done as Any)))
        if (done) {
            EventManager.get().publish(IslandEvent.timer("Timer complete", "0:00", R.drawable.ic_timer,
                mapOf("done" to true as Any)))
        }
    }

    fun stopTimer() {
        stopTick()
        endTime = 0L
        EventManager.get().dismiss("timer")
    }

    fun timerRemaining(): Long {
        if (endTime <= 0) return 0
        return Math.max(0, endTime - System.currentTimeMillis())
    }

    fun startStopwatch() {
        stopTick()
        stopwatchStart = System.currentTimeMillis()
        stopwatchRunning = true
        startTick()
    }

    fun stopStopwatch() {
        stopTick()
        stopwatchRunning = false
        EventManager.get().dismiss("timer")
    }

    fun stopwatchElapsed(): Long {
        if (!stopwatchRunning || stopwatchStart <= 0) return 0
        return System.currentTimeMillis() - stopwatchStart
    }

    private fun startTick() {
        stopTick()
        tick = Runnable { onTick(); handler.postDelayed(tick!!, 1000) }
        handler.post(tick!!)
    }

    private fun stopTick() {
        tick?.let { handler.removeCallbacks(it) }
        tick = null
    }

    private fun onTick() {
        if (endTime > 0) {
            val remaining = timerRemaining()
            val label = "Timer"
            val done = remaining <= 0
            EventManager.get().publish(IslandEvent.timer(
                label, formatTime(remaining), R.drawable.ic_timer,
                mapOf("remaining" to remaining, "done" to done as Any)))
            if (done) {
                endTime = 0L
                EventManager.get().publish(IslandEvent.timer("Timer complete", "0:00", R.drawable.ic_timer,
                    mapOf("done" to true as Any)))
                stopTick()
            }
        } else if (stopwatchRunning) {
            val elapsed = stopwatchElapsed()
            EventManager.get().publish(IslandEvent.timer(
                "Stopwatch", formatTime(elapsed), R.drawable.ic_timer,
                mapOf("elapsed" to elapsed)))
        }
    }

    private fun formatTime(ms: Long): String {
        val s = (ms / 1000) % 60
        val m = (ms / 60000) % 60
        val h = ms / 3600000
        return if (h > 0) "$h:${String.format("%02d", m)}:${String.format("%02d", s)}"
        else "$m:${String.format("%02d", s)}"
    }
}
