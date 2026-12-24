package com.manglishvoice.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextInsertionGatewayTest {

    private class FakeEditorConnection(
        var text: String = "",
        var selected: String? = null,
        var throwOnCommit: Boolean = false
    ) : EditorConnection {
        var beginCalls = 0
        var endCalls = 0
        var lastCommitted: String? = null
        var lastDeletedCount: Int = 0

        override fun beginBatchEdit(): Boolean {
            beginCalls++
            return true
        }

        override fun endBatchEdit(): Boolean {
            endCalls++
            return true
        }

        override fun commitText(text: CharSequence, newCursorPosition: Int): Boolean {
            if (throwOnCommit) throw IllegalStateException("editor closed")
            lastCommitted = text.toString()
            if (text.isEmpty() && !selected.isNullOrEmpty()) {
                selected = null
            } else {
                this.text += text
            }
            return true
        }

        override fun getSelectedText(flags: Int): CharSequence? = selected

        override fun getTextBeforeCursor(length: Int, flags: Int): CharSequence {
            return if (text.length <= length) text else text.takeLast(length)
        }

        override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean {
            lastDeletedCount = beforeLength
            text = text.dropLast(beforeLength.coerceAtMost(text.length))
            return true
        }
    }

    @Test
    fun `commits text inside balanced batch edit for active session`() {
        val manager = EditorSessionManager()
        val session = manager.startSession("com.example", 1, false, EditorAction.NONE, false)
        val fake = FakeEditorConnection()
        val gateway = TextInsertionGateway(manager) { fake }

        val result = gateway.commitText(session.sessionId, "Naale varum")
        assertEquals(InsertionResult.Inserted, result)
        assertEquals("Naale varum", fake.text)
        assertEquals(1, fake.beginCalls)
        assertEquals(1, fake.endCalls)
    }

    @Test
    fun `rejects stale session and empty text without touching connection`() {
        val manager = EditorSessionManager()
        val oldSession = manager.startSession("com.app1", 1, false, EditorAction.NONE, false)
        manager.startSession("com.app2", 2, false, EditorAction.NONE, false)
        val fake = FakeEditorConnection()
        val gateway = TextInsertionGateway(manager) { fake }

        assertEquals(InsertionResult.StaleSession, gateway.commitText(oldSession.sessionId, "stale"))
        assertEquals(InsertionResult.EmptyText, gateway.commitText(oldSession.sessionId, ""))
        assertEquals(0, fake.beginCalls)
        assertEquals(0, fake.endCalls)
    }

    @Test
    fun `returns NoConnection when connection is null`() {
        val manager = EditorSessionManager()
        val session = manager.startSession("com.app", 1, false, EditorAction.NONE, false)
        val gateway = TextInsertionGateway(manager) { null }

        assertEquals(InsertionResult.NoConnection, gateway.commitText(session.sessionId, "hello"))
        assertEquals(InsertionResult.NoConnection, gateway.deleteBeforeCursor(session.sessionId))
    }

    @Test
    fun `closes batch edit even when editor throws exception`() {
        val manager = EditorSessionManager()
        val session = manager.startSession("com.app", 1, false, EditorAction.NONE, false)
        val fake = FakeEditorConnection(throwOnCommit = true)
        val gateway = TextInsertionGateway(manager) { fake }

        val result = gateway.commitText(session.sessionId, "hello")
        assertTrue(result is InsertionResult.Failed)
        assertEquals(1, fake.beginCalls)
        assertEquals(1, fake.endCalls)
    }

    @Test
    fun `deletes selection first then unicode grapheme before cursor`() {
        val manager = EditorSessionManager()
        val session = manager.startSession("com.app", 1, false, EditorAction.NONE, false)
        val fake = FakeEditorConnection(text = "hi👍", selected = "sel")
        val gateway = TextInsertionGateway(manager) { fake }

        assertEquals(InsertionResult.Deleted, gateway.deleteBeforeCursor(session.sessionId))
        assertEquals("", fake.lastCommitted)

        assertEquals(InsertionResult.Deleted, gateway.deleteBeforeCursor(session.sessionId))
        assertEquals(2, fake.lastDeletedCount)
        assertEquals("hi", fake.text)
        assertEquals(2, fake.beginCalls)
        assertEquals(2, fake.endCalls)
    }
}
