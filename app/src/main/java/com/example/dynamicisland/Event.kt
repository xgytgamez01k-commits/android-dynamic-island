package com.example.dynamicisland

/**
 * A single Dynamic Island event.
 *
 * Every feature publishes events through [EventManager], so the island always displays the
 * highest-priority active event and transitions smoothly between events. Carrying the data in
 * a single consistent type avoids creating a separate, conflicting system per feature.
 *
 * Platform limitation: Android does not expose third-party telephony, media-session or
 * recording state to arbitrary apps. Where a feature depends on an app-owned flow (for example
 * screen recording or voice recording), the island reports the app's own session. See README.
 */
data class IslandEvent(
    val id: String,
    val category: Category,
    val priority: Int = 0,
    val title: String = "",
    val subtitle: String = "",
    val icon: Int = 0, // drawable resource id
    val data: Map<String, Any> = emptyMap(),
    val startTime: Long = System.currentTimeMillis(),
    /** ms the event stays alive; 0 = remains until explicitly dismissed. */
    val durationMs: Long = 0,
    val autoDismiss: Boolean = true,
    val dismissOnTap: Boolean = false,
) {
    enum class Category {
        MUSIC, CALL, CHARGING, VOLUME, SCREEN_RECORD, VOICE_RECORD, NOTIFICATION, TIMER, SYSTEM
    }

    fun isExpired(now: Long = System.currentTimeMillis()): Boolean =
        durationMs > 0 && now - startTime > durationMs

    companion object {
        fun music(
            title: String,
            subtitle: String = "",
            icon: Int = 0,
            data: Map<String, Any> = emptyMap(),
            autoDismiss: Boolean = false,
            durationMs: Long = 0,
        ) =
            IslandEvent("music", Category.MUSIC, 40, title, subtitle, icon, data, startTime = System.currentTimeMillis(), durationMs = durationMs, autoDismiss = autoDismiss)

        fun call(
            title: String,
            subtitle: String = "",
            icon: Int = 0,
            data: Map<String, Any> = emptyMap(),
        ) =
            IslandEvent("call", Category.CALL, 90, title, subtitle, icon, data, startTime = System.currentTimeMillis(), autoDismiss = false)

        fun charging(
            title: String,
            subtitle: String = "",
            icon: Int = 0,
            data: Map<String, Any> = emptyMap(),
            autoDismiss: Boolean = true,
            durationMs: Long = 0,
        ) =
            IslandEvent("charging", Category.CHARGING, 30, title, subtitle, icon, data, startTime = System.currentTimeMillis(), durationMs = durationMs, autoDismiss = autoDismiss)

        fun volume(
            title: String,
            subtitle: String = "",
            icon: Int = 0,
            data: Map<String, Any> = emptyMap(),
        ) =
            IslandEvent("volume", Category.VOLUME, 20, title, subtitle, icon, data, startTime = System.currentTimeMillis(), durationMs = 4000, autoDismiss = true)

        fun screenRecord(
            title: String,
            subtitle: String = "",
            icon: Int = 0,
            data: Map<String, Any> = emptyMap(),
            autoDismiss: Boolean = false,
            durationMs: Long = 0,
        ) =
            IslandEvent("screen-record", Category.SCREEN_RECORD, 75, title, subtitle, icon, data, startTime = System.currentTimeMillis(), durationMs = durationMs, autoDismiss = autoDismiss)

        fun voiceRecord(
            title: String,
            subtitle: String = "",
            icon: Int = 0,
            data: Map<String, Any> = emptyMap(),
            autoDismiss: Boolean = false,
            durationMs: Long = 0,
        ) =
            IslandEvent("voice-record", Category.VOICE_RECORD, 75, title, subtitle, icon, data, startTime = System.currentTimeMillis(), durationMs = durationMs, autoDismiss = autoDismiss)

        fun notification(
            title: String,
            subtitle: String = "",
            icon: Int = 0,
            data: Map<String, Any> = emptyMap(),
        ) =
            IslandEvent("notification", Category.NOTIFICATION, 35, title, subtitle, icon, data, startTime = System.currentTimeMillis(), durationMs = 8000, autoDismiss = true)

        fun timer(
            title: String,
            subtitle: String = "",
            icon: Int = 0,
            data: Map<String, Any> = emptyMap(),
        ) =
            IslandEvent("timer", Category.TIMER, 45, title, subtitle, icon, data, startTime = System.currentTimeMillis(), autoDismiss = false)
    }
}
