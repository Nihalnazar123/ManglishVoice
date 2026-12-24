package com.manglishvoice.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorSessionManagerTest {

    @Test
    fun `initial state has no active session`() {
        val manager = EditorSessionManager()
        assertNull(manager.currentSession())
        assertNull(manager.currentSessionId())
        assertFalse(manager.isValid(1L))
    }

    @Test
    fun `starting a new session invalidates previous session id`() {
        val manager = EditorSessionManager()
        val first = manager.startSession("com.example.chat", 1, false, EditorAction.SEND, false)
        assertTrue(manager.isValid(first.sessionId))
        assertEquals(first.sessionId, manager.currentSessionId())

        val second = manager.startSession("com.example.mail", 2, false, EditorAction.NEWLINE, true)
        assertNotEquals(first.sessionId, second.sessionId)
        assertFalse(manager.isValid(first.sessionId))
        assertTrue(manager.isValid(second.sessionId))
        assertEquals("com.example.mail", manager.currentSession()?.packageName)
    }

    @Test
    fun `invalidating marks active session inactive and rejects its id`() {
        val manager = EditorSessionManager()
        val session = manager.startSession("com.example.notes", 10, true, EditorAction.DONE, false)
        assertTrue(manager.isValid(session.sessionId))

        manager.invalidate()
        assertFalse(manager.isValid(session.sessionId))
        assertNull(manager.currentSessionId())
        assertFalse(manager.currentSession()?.isActive ?: true)
    }
}
