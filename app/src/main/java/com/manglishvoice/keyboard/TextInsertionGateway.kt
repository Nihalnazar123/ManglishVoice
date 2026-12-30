package com.manglishvoice.keyboard

import android.view.inputmethod.InputConnection

/**
 * Result of an attempted text insertion or deletion into the active editor.
 */
sealed class InsertionResult {
    data object Inserted : InsertionResult()
    data object Deleted : InsertionResult()
    data object StaleSession : InsertionResult()
    data object NoConnection : InsertionResult()
    data object EmptyText : InsertionResult()
    data class Failed(val reason: String) : InsertionResult()
}

/**
 * Minimal abstraction over [InputConnection] so [TextInsertionGateway] can be unit-tested on the JVM.
 */
interface EditorConnection {
    fun beginBatchEdit(): Boolean
    fun endBatchEdit(): Boolean
    fun commitText(text: CharSequence, newCursorPosition: Int): Boolean
    fun setComposingText(text: CharSequence, newCursorPosition: Int): Boolean =
        commitText(text, newCursorPosition)
    fun finishComposingText(): Boolean = true
    fun getSelectedText(flags: Int): CharSequence?
    fun getTextBeforeCursor(length: Int, flags: Int): CharSequence?
    fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean
}

/**
 * Production adapter delegating to Android's [InputConnection].
 */
class InputConnectionAdapter(
    private val inputConnection: InputConnection
) : EditorConnection {
    override fun beginBatchEdit(): Boolean = inputConnection.beginBatchEdit()
    override fun endBatchEdit(): Boolean = inputConnection.endBatchEdit()
    override fun commitText(text: CharSequence, newCursorPosition: Int): Boolean =
        inputConnection.commitText(text, newCursorPosition)
    override fun setComposingText(text: CharSequence, newCursorPosition: Int): Boolean =
        inputConnection.setComposingText(text, newCursorPosition)
    override fun finishComposingText(): Boolean = inputConnection.finishComposingText()
    override fun getSelectedText(flags: Int): CharSequence? = inputConnection.getSelectedText(flags)
    override fun getTextBeforeCursor(length: Int, flags: Int): CharSequence? =
        inputConnection.getTextBeforeCursor(length, flags)
    override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean =
        inputConnection.deleteSurroundingText(beforeLength, afterLength)
}

/**
 * Safe gateway for committing and deleting text in the active editor.
 *
 * Guarantees:
 * - Revalidates [sessionId] against [EditorSessionManager] before touching the editor.
 * - Handles null [EditorConnection] cleanly.
 * - Wraps edits in `beginBatchEdit()` / `endBatchEdit()` inside `try / finally`.
 * - Never logs user text.
 */
class TextInsertionGateway(
    private val sessionManager: EditorSessionManager,
    private val connectionProvider: () -> EditorConnection?
) {
    /**
     * Replaces the current word before the cursor with [replacement] (and optionally appends a
     * trailing space when [appendSpace] is true) inside a single atomic batch edit.
     */
    fun replaceWordBeforeCursor(
        sessionId: Long,
        currentWordLength: Int,
        replacement: String,
        appendSpace: Boolean = false
    ): InsertionResult {
        if (replacement.isEmpty()) return InsertionResult.EmptyText
        if (!sessionManager.isValid(sessionId)) return InsertionResult.StaleSession

        val connection = connectionProvider() ?: return InsertionResult.NoConnection
        return executeBatchEdit(connection) {
            if (!sessionManager.isValid(sessionId)) {
                return@executeBatchEdit InsertionResult.StaleSession
            }
            connection.finishComposingText()
            if (currentWordLength > 0) {
                connection.deleteSurroundingText(currentWordLength, 0)
            }
            val textToCommit = if (appendSpace) "$replacement " else replacement
            val committed = connection.commitText(textToCommit, 1)
            if (committed) InsertionResult.Inserted else InsertionResult.Failed("replaceWord commitText failed")
        }
    }

    /**
     * Reads text immediately before the cursor safely for suggestion generation.
     */
    fun readTextBeforeCursor(sessionId: Long, maxChars: Int = SUGGESTION_LOOKBACK_CHARS): CharSequence? {
        if (!sessionManager.isValid(sessionId)) return null
        val connection = connectionProvider() ?: return null
        return runCatching { connection.getTextBeforeCursor(maxChars, 0) }.getOrNull()
    }

    /**
     * Commits [text] into the active editor only if [sessionId] is still valid.
     */
    fun commitText(sessionId: Long, text: String): InsertionResult {
        if (text.isEmpty()) return InsertionResult.EmptyText
        if (!sessionManager.isValid(sessionId)) return InsertionResult.StaleSession

        val connection = connectionProvider() ?: return InsertionResult.NoConnection
        return executeBatchEdit(connection) {
            if (!sessionManager.isValid(sessionId)) {
                return@executeBatchEdit InsertionResult.StaleSession
            }
            val committed = connection.commitText(text, 1)
            if (committed) InsertionResult.Inserted else InsertionResult.Failed("commitText returned false")
        }
    }

    /**
     * Deletes the active selection if present, otherwise removes the last grapheme cluster
     * before the cursor using [UnicodeTextHelper].
     */
    fun deleteBeforeCursor(sessionId: Long): InsertionResult {
        if (!sessionManager.isValid(sessionId)) return InsertionResult.StaleSession

        val connection = connectionProvider() ?: return InsertionResult.NoConnection
        return executeBatchEdit(connection) {
            if (!sessionManager.isValid(sessionId)) {
                return@executeBatchEdit InsertionResult.StaleSession
            }
            val selected = connection.getSelectedText(0)
            if (!selected.isNullOrEmpty()) {
                val cleared = connection.commitText("", 1)
                return@executeBatchEdit if (cleared) {
                    InsertionResult.Deleted
                } else {
                    InsertionResult.Failed("commitText clear selection returned false")
                }
            }

            val beforeCursor = connection.getTextBeforeCursor(DELETE_LOOKBACK_CHARS, 0)
            val deleteCount = UnicodeTextHelper.lastGraphemeLength(beforeCursor)
            if (deleteCount == 0) {
                return@executeBatchEdit InsertionResult.Failed("nothing to delete")
            }

            val deleted = connection.deleteSurroundingText(deleteCount, 0)
            if (deleted) InsertionResult.Deleted else InsertionResult.Failed("deleteSurroundingText returned false")
        }
    }

    private fun executeBatchEdit(
        connection: EditorConnection,
        block: () -> InsertionResult
    ): InsertionResult {
        var batchStarted = false
        return try {
            batchStarted = connection.beginBatchEdit()
            block()
        } catch (e: RuntimeException) {
            InsertionResult.Failed(e.javaClass.simpleName)
        } finally {
            if (batchStarted) {
                runCatching { connection.endBatchEdit() }
            }
        }
    }

    companion object {
        // Enough context to cover multi-code-point ZWJ emoji sequences and Malayalam conjuncts.
        private const val DELETE_LOOKBACK_CHARS = 32
        private const val SUGGESTION_LOOKBACK_CHARS = 64
    }
}
