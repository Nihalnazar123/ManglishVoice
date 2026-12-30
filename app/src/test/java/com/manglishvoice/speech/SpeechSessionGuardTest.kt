package com.manglishvoice.speech

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechSessionGuardTest {

    @Test
    fun `initial state is inactive`() {
        val guard = SpeechSessionGuard()
        assertFalse(guard.isActive())
        assertNull(guard.activeEditorSessionId())
        assertFalse(guard.acceptPartial(1L))
        assertFalse(guard.acceptTerminal(1L))
    }

    @Test
    fun `accepts partials while active and allows exactly one terminal result`() {
        val guard = SpeechSessionGuard()
        val gen = guard.begin(editorSessionId = 42L)
        assertTrue(guard.isActive())
        assertEquals(42L, guard.activeEditorSessionId())

        assertTrue(guard.acceptPartial(gen))
        assertTrue(guard.acceptPartial(gen))

        // First terminal result succeeds; duplicate terminal & late partials are dropped.
        assertTrue(guard.acceptTerminal(gen))
        assertFalse(guard.acceptTerminal(gen))
        assertFalse(guard.acceptPartial(gen))
        assertFalse(guard.isActive())
        assertNull(guard.activeEditorSessionId())
    }

    @Test
    fun `new session invalidates previous generation token`() {
        val guard = SpeechSessionGuard()
        val gen1 = guard.begin(editorSessionId = 1L)
        val gen2 = guard.begin(editorSessionId = 2L)
        assertNotEquals(gen1, gen2)

        assertFalse(guard.acceptPartial(gen1))
        assertFalse(guard.acceptTerminal(gen1))
        assertTrue(guard.acceptPartial(gen2))
        assertTrue(guard.acceptTerminal(gen2))
    }

    @Test
    fun `cancel invalidates active session and blocks late callbacks`() {
        val guard = SpeechSessionGuard()
        val gen = guard.begin(editorSessionId = 9L)
        assertTrue(guard.isActive())

        guard.cancel()
        assertFalse(guard.isActive())
        assertNull(guard.activeEditorSessionId())
        assertFalse(guard.acceptPartial(gen))
        assertFalse(guard.acceptTerminal(gen))
    }
}
