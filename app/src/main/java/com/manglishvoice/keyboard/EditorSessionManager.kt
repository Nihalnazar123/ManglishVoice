package com.manglishvoice.keyboard

import java.util.concurrent.atomic.AtomicLong

/**
 * Snapshot of the currently active editor session.
 *
 * Async callbacks (such as future speech recognition or correction) must capture [sessionId]
 * when work starts and verify it is still valid before committing text.
 */
data class EditorSession(
    val sessionId: Long,
    val packageName: String?,
    val fieldId: Int,
    val isSensitive: Boolean,
    val action: EditorAction,
    val isMultiLine: Boolean,
    val isActive: Boolean
)

/**
 * Tracks editor focus sessions and invalidates stale asynchronous results across focus,
 * field, app, or keyboard visibility changes.
 */
class EditorSessionManager {
    private val idCounter = AtomicLong(0L)
    private var activeSession: EditorSession? = null

    @Synchronized
    fun startSession(
        packageName: String?,
        fieldId: Int,
        isSensitive: Boolean,
        action: EditorAction,
        isMultiLine: Boolean
    ): EditorSession {
        val session = EditorSession(
            sessionId = idCounter.incrementAndGet(),
            packageName = packageName,
            fieldId = fieldId,
            isSensitive = isSensitive,
            action = action,
            isMultiLine = isMultiLine,
            isActive = true
        )
        activeSession = session
        return session
    }

    @Synchronized
    fun currentSession(): EditorSession? = activeSession

    @Synchronized
    fun currentSessionId(): Long? = activeSession?.takeIf { it.isActive }?.sessionId

    @Synchronized
    fun isValid(sessionId: Long): Boolean {
        val session = activeSession ?: return false
        return session.isActive && session.sessionId == sessionId
    }

    @Synchronized
    fun invalidate() {
        activeSession = activeSession?.copy(isActive = false)
    }
}
