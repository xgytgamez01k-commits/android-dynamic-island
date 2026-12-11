package com.example.dynamicisland

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Unit tests for the central event manager (pure Kotlin, runs on the JVM without a device). */
class EventManagerTest {

    @Test
    fun publish_setsCurrentEvent() {
        val em = EventManager()
        em.publish(IslandEvent.music("Song", "Artist", 0, mapOf()))
        val ev = em.currentEvent()
        assertEquals("Song", ev?.title)
        assertEquals(IslandEvent.Category.MUSIC, ev?.category)
    }

    @Test
    fun higherPriorityInterruptsLower() {
        val em = EventManager()
        em.publish(IslandEvent.music("Music", "", 0, mapOf()))
        em.publish(IslandEvent.call("Incoming", "", 0, mapOf()))
        assertEquals(IslandEvent.Category.CALL, em.currentEvent()!!.category)
        assertEquals("Incoming", em.currentEvent()!!.title)
    }

    @Test
    fun dismissResumesNextHighestPriority() {
        val em = EventManager()
        em.publish(IslandEvent.music("Music", "", 0, mapOf()))
        em.publish(IslandEvent.call("Call", "", 0, mapOf()))
        em.dismiss("call")
        assertEquals(IslandEvent.Category.MUSIC, em.currentEvent()!!.category)
        assertEquals("Music", em.currentEvent()!!.title)
    }

    @Test
    fun sameIdReplacesInPlace() {
        val em = EventManager()
        em.publish(IslandEvent.music("First", "", 0, mapOf()))
        em.publish(IslandEvent.music("Second", "", 0, mapOf()))
        assertEquals("Second", em.currentEvent()!!.title)
        // queue should not contain duplicates
    }

    @Test
    fun dismissAllClears() {
        val em = EventManager()
        em.publish(IslandEvent.music("Music", "", 0, mapOf()))
        em.publish(IslandEvent.charging("Charging", "", 0, mapOf()))
        em.dismissAll()
        assertNull(em.currentEvent())
    }

    @Test
    fun expiry() {
        val now = System.currentTimeMillis()
        val fresh = IslandEvent("music", IslandEvent.Category.MUSIC, 40, "x", "", 0, mapOf(), startTime = now, durationMs = 5000)
        assertTrue(!fresh.isExpired(now))
        val stale = IslandEvent("music", IslandEvent.Category.MUSIC, 40, "x", "", 0, mapOf(), startTime = now - 10000, durationMs = 5000)
        assertTrue(stale.isExpired(now))
    }
}
