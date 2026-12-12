package com.example.dynamicisland

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build

/**
 * Detects real device charging state via [BatteryManager] sticky broadcasts and publishes
 * island events. No fake events are ever generated.
 *
 * The [enabled] flag is controlled by the user via the companion app's feature switch and is
 * checked before every event is published.
 */
class ChargingManager(private val context: Context) {
    var enabled: Boolean = true
        private set

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (!enabled) return
            onBatteryChanged(intent)
        }
    }
    private var registered = false

    fun start(enabled: Boolean) {
        this.enabled = enabled
        if (registered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
        registered = true
        // Publish current state immediately so the island reflects reality.
        val sticky = context.applicationContext.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        onBatteryChanged(sticky)
    }

    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
        if (!enabled) {
            stop()
        } else if (!registered) {
            start(enabled)
        }
    }

    fun stop() {
        if (registered) {
            try { context.unregisterReceiver(receiver) } catch (_: IllegalArgumentException) { /* already unregistered */ }
            registered = false
        }
        EventManager.get().dismiss("charging")
        EventManager.get().dismiss("battery-low")
        EventManager.get().dismiss("battery-full")
    }

    private fun onBatteryChanged(intent: Intent?) {
        if (!enabled) return
        val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 1) ?: 1
        val pct = if (level >= 0 && scale > 0) level * 100 / scale else -1
        val charging = plugged != 0
        val em = EventManager.get()

        if (charging) {
            em.publish(IslandEvent.charging("Charging", "$pct% battery", R.drawable.ic_battery_charging,
                mapOf("percent" to pct, "plugged" to plugged)))
        } else {
            em.dismiss("charging")
            if (plugged == 0) {
                em.publish(IslandEvent.charging("Charger disconnected", "$pct% remaining", R.drawable.ic_battery,
                    mapOf("percent" to pct, "plugged" to 0), durationMs = 5000))
            }
        }

        if (pct >= 0) {
            if (pct == 100 && charging) {
                em.publish(IslandEvent("battery-full", IslandEvent.Category.SYSTEM, 25,
                    "Fully charged", "Battery at 100%", R.drawable.ic_battery_full,
                    mapOf("percent" to pct), durationMs = 6000))
            } else if (pct <= 15 && !charging) {
                em.publish(IslandEvent("battery-low", IslandEvent.Category.SYSTEM, 25,
                    "Low battery", "$pct% remaining", R.drawable.ic_battery_low,
                    mapOf("percent" to pct), durationMs = 8000))
            } else {
                em.dismiss("battery-low")
                em.dismiss("battery-full")
            }
        }
    }
}
