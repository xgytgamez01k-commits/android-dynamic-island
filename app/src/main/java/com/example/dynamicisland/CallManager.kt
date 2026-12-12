package com.example.dynamicisland

import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.telephony.PhoneStateListener
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat

/**
 * Mirrors real call state via [TelephonyManager]. Requires
 * [android.Manifest.permission.READ_PHONE_STATE]. If the permission is not granted, call events
 * are simply not produced — no bypass of Android restrictions.
 *
 * The [enabled] flag is gated by the user's feature switch.
 */
class CallManager(private val context: Context) {
    private val telephony = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
    private val handler = Handler(Looper.getMainLooper())
    private var callStartTime = 0L
    private var tick: Runnable? = null
    private var started = false
    private var granted = false
    var enabled: Boolean = true
        private set

    private val listener = object : PhoneStateListener() {
        override fun onCallStateChanged(state: Int, incomingNumber: String?) {
            if (!enabled) return
            when (state) {
                TelephonyManager.CALL_STATE_RINGING -> onRinging(incomingNumber)
                TelephonyManager.CALL_STATE_OFFHOOK -> onOffhook()
                TelephonyManager.CALL_STATE_IDLE -> onIdle()
            }
        }
    }

    fun start(enabled: Boolean) {
        this.enabled = enabled
        if (started) return
        granted = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
        if (granted && enabled) {
            telephony.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)
        }
        started = true
    }

    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
        if (!enabled) {
            stop()
        } else if (!started) {
            start(enabled)
        }
    }

    fun stop() {
        if (started) {
            telephony.listen(listener, PhoneStateListener.LISTEN_NONE)
            stopTick()
            EventManager.get().dismiss("call")
        }
        started = false
    }

    private fun onRinging(number: String?) {
        EventManager.get().publish(IslandEvent.call(
            "Incoming call", number ?: "Unknown caller", R.drawable.ic_call,
            mapOf("number" to (number ?: ""))
        ))
    }

    private fun onOffhook() {
        EventManager.get().dismiss("call")
        callStartTime = System.currentTimeMillis()
        EventManager.get().publish(IslandEvent.call(
            "Call in progress", "Ongoing", R.drawable.ic_call,
            mapOf("ongoing" to true as Any)
        ))
        startTick()
    }

    private fun onIdle() {
        stopTick()
        EventManager.get().dismiss("call")
        callStartTime = 0L
    }

    private fun startTick() {
        stopTick()
        tick = Runnable {
            updateDuration()
            handler.postDelayed(tick!!, 1000)
        }
        handler.post(tick!!)
    }

    private fun stopTick() {
        tick?.let { handler.removeCallbacks(it) }
        tick = null
    }

    private fun updateDuration() {
        if (!enabled || callStartTime <= 0) return
        val secs = (System.currentTimeMillis() - callStartTime) / 1000
        val m = secs / 60
        val s = secs % 60
        EventManager.get().publish(IslandEvent.call(
            "Call in progress", String.format("%02d:%02d", m, s), R.drawable.ic_call,
            mapOf("ongoing" to true as Any, "duration" to secs)
        ))
    }
}
