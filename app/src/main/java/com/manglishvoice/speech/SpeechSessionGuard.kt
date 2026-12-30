package com.manglishvoice.speech

import java.util.concurrent.atomic.AtomicLong

/**
 * Thread-safe generation token guard for speech recognition sessions.
 *
 * Prevents duplicate terminal callbacks (`FinalResult` / `Error`) and discards stale results
 * arriving after cancel, stop, or editor focus switches.
 */
class SpeechSessionGuard {
    private val generationCounter = AtomicLong(0L)
    private var activeGeneration: Long = 0L
    private var activeEditorSessionId: Long? = null
    private var terminalEmitted: Boolean = false

    @Synchronized
    fun begin(editorSessionId: Long): Long {
        val generation = generationCounter.incrementAndGet()
        activeGeneration = generation
        activeEditorSessionId = editorSessionId
        terminalEmitted = false
        return generation
    }

    @Synchronized
    fun acceptPartial(generation: Long): Boolean {
        return activeGeneration == generation && !terminalEmitted
    }

    @Synchronized
    fun acceptTerminal(generation: Long): Boolean {
        if (activeGeneration != generation || terminalEmitted) {
            return false
        }
        terminalEmitted = true
        return true
    }

    @Synchronized
    fun cancel() {
        activeGeneration = 0L
        activeEditorSessionId = null
        terminalEmitted = true
    }

    @Synchronized
    fun activeEditorSessionId(): Long? {
        return if (activeGeneration != 0L && !terminalEmitted) activeEditorSessionId else null
    }

    @Synchronized
    fun isActive(): Boolean {
        return activeGeneration != 0L && !terminalEmitted
    }
}
