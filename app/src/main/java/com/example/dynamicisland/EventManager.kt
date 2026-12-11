package com.example.dynamicisland

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Central, prioritised event queue for the Dynamic Island.
 *
 * All features publish [IslandEvent]s here. The island displays the highest-priority active
 * event; when it ends, the next queued event resumes automatically (for example music resumes
 * after a call ends). Time-limited events (volume, notifications) are dismissed by the UI layer
 * after [IslandEvent.durationMs] elapses.
 *
 * Pure Kotlin (no Android framework types) so it can be unit tested on the JVM.
 */
class EventManager {
    private val _current = MutableStateFlow<IslandEvent?>(null)
    /** The event the island should show right now. */
    val current: StateFlow<IslandEvent?> = _current

    private val queue = mutableListOf<IslandEvent>()
    private val lock = Any()

    /** Publish or replace an event. An event with the same id replaces the existing one. */
    fun publish(event: IslandEvent) {
        synchronized(lock) {
            queue.removeAll { it.id == event.id }
            queue.add(event)
            recomputeLocked()
        }
    }

    /** Remove a specific event by id. */
    fun dismiss(id: String) {
        synchronized(lock) {
            val removed = queue.removeAll { it.id == id }
            if (removed && _current.value?.id == id) _current.value = null
            recomputeLocked()
        }
    }

    /** Remove all events of a category. */
    fun dismissCategory(category: IslandEvent.Category) {
        synchronized(lock) {
            val removed = queue.removeAll { it.category == category }
            if (removed && _current.value?.category == category) _current.value = null
            recomputeLocked()
        }
    }

    /** Clear every event. */
    fun dismissAll() {
        synchronized(lock) {
            queue.clear()
            _current.value = null
        }
    }

    /** Synchronous snapshot of the active event (useful in tests). */
    fun currentEvent(): IslandEvent? = _current.value

    private fun recomputeLocked() {
        val active = queue.toMutableList()
        queue.clear()
        queue.addAll(active)
        _current.value = active.maxByOrNull { it.priority }
    }

    companion object {
        @Volatile private var instance: EventManager? = null
        fun get(): EventManager =
            instance ?: synchronized(this) {
                instance ?: EventManager().also { instance = it }
            }
    }
}
