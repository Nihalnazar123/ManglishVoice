package com.manglishvoice.keyboard

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.core.content.ContextCompat
import com.manglishvoice.MainActivity
import com.manglishvoice.R

/**
 * Native Android system keyboard service for Manglish Voice.
 *
 * Phase 4 adds editor session tracking, stale-callback guards, batch-edit safety,
 * sensitive-field voice blocking, editor-action handling, and grapheme-safe deletion.
 * Speech recognition arrives in Phase 5.
 */
class ManglishInputMethod : InputMethodService() {

    private val sessionManager = EditorSessionManager()
    private val insertionGateway = TextInsertionGateway(sessionManager) {
        currentInputConnection?.let(::InputConnectionAdapter)
    }

    private var keyboardView: ManglishKeyboardView? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val resetStatusRunnable = Runnable {
        keyboardView?.resetStatusMessage()
    }

    override fun onCreateInputView(): View {
        val view = ManglishKeyboardView(
            context = this,
            onKeyText = ::handleKeyText,
            onBackspace = ::handleBackspace,
            onEnter = ::handleEnter,
            onMicClick = ::handleMicClick
        )
        keyboardView = view
        sessionManager.currentSession()?.let { applyVoicePolicy(it) }
        return view
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        startEditorSession(attribute)
        mainHandler.removeCallbacks(resetStatusRunnable)
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        val session = startEditorSession(info)
        mainHandler.removeCallbacks(resetStatusRunnable)
        keyboardView?.resetStatusMessage()
        applyVoicePolicy(session)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        mainHandler.removeCallbacks(resetStatusRunnable)
        sessionManager.invalidate()
        keyboardView?.release()
        super.onFinishInputView(finishingInput)
    }

    override fun onFinishInput() {
        mainHandler.removeCallbacks(resetStatusRunnable)
        sessionManager.invalidate()
        super.onFinishInput()
    }

    override fun onWindowHidden() {
        mainHandler.removeCallbacks(resetStatusRunnable)
        sessionManager.invalidate()
        keyboardView?.release()
        super.onWindowHidden()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        sessionManager.invalidate()
        keyboardView?.release()
        keyboardView = null
        super.onDestroy()
    }

    /**
     * Commits finalized voice-to-Manglish text only if [sessionId] matches the active editor.
     */
    fun commitVoiceText(sessionId: Long, text: String): InsertionResult {
        return insertionGateway.commitText(sessionId, text)
    }

    private fun startEditorSession(info: EditorInfo?): EditorSession {
        val inputType = info?.inputType ?: InputType.TYPE_NULL
        val imeOptions = info?.imeOptions ?: 0
        val actionId = info?.actionId ?: 0
        val isSensitive = EditorClassifier.isSensitiveInput(inputType)
        val isMultiLine = EditorClassifier.isMultiLine(inputType)
        val action = EditorClassifier.resolveAction(inputType, imeOptions, actionId)
        return sessionManager.startSession(
            packageName = info?.packageName,
            fieldId = info?.fieldId ?: 0,
            isSensitive = isSensitive,
            action = action,
            isMultiLine = isMultiLine
        )
    }

    private fun applyVoicePolicy(session: EditorSession) {
        keyboardView?.setVoiceEnabled(!session.isSensitive)
    }

    private fun handleKeyText(text: String) {
        val sessionId = sessionManager.currentSessionId() ?: return
        insertionGateway.commitText(sessionId, text)
    }

    private fun handleBackspace() {
        val sessionId = sessionManager.currentSessionId() ?: return
        val result = insertionGateway.deleteBeforeCursor(sessionId)
        if (result is InsertionResult.Failed && sessionManager.isValid(sessionId)) {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
        }
    }

    private fun handleEnter() {
        val session = sessionManager.currentSession() ?: return
        if (!session.isActive) return
        val ic = currentInputConnection ?: return

        when (session.action) {
            EditorAction.NEWLINE -> insertionGateway.commitText(session.sessionId, "\n")
            EditorAction.GO -> performEditorActionOrFallback(ic, EditorInfo.IME_ACTION_GO)
            EditorAction.SEARCH -> performEditorActionOrFallback(ic, EditorInfo.IME_ACTION_SEARCH)
            EditorAction.SEND -> performEditorActionOrFallback(ic, EditorInfo.IME_ACTION_SEND)
            EditorAction.NEXT -> performEditorActionOrFallback(ic, EditorInfo.IME_ACTION_NEXT)
            EditorAction.DONE -> performEditorActionOrFallback(ic, EditorInfo.IME_ACTION_DONE)
            EditorAction.CUSTOM -> {
                val customId = currentInputEditorInfo?.actionId ?: 0
                if (customId == 0 || !ic.performEditorAction(customId)) {
                    fallbackEnter()
                }
            }
            EditorAction.NONE -> fallbackEnter()
        }
    }

    private fun performEditorActionOrFallback(
        ic: android.view.inputmethod.InputConnection,
        imeAction: Int
    ) {
        if (!ic.performEditorAction(imeAction)) {
            fallbackEnter()
        }
    }

    private fun fallbackEnter() {
        if (!sendDefaultEditorAction(true)) {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
        }
    }

    private fun handleMicClick() {
        val session = sessionManager.currentSession()
        if (session == null || !session.isActive) {
            return
        }
        if (session.isSensitive) {
            showTemporaryStatus(getString(R.string.kb_mic_disabled_sensitive))
            return
        }

        val hasMicPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasMicPermission) {
            showTemporaryStatus(getString(R.string.kb_mic_permission_notice))
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra(MainActivity.EXTRA_OPEN_MIC_PERMISSION, true)
            }
            startActivity(intent)
            return
        }

        // SpeechEngine implementation arrives in Phase 5.
        showTemporaryStatus(getString(R.string.kb_mic_phase_notice))
    }

    private fun showTemporaryStatus(message: String) {
        keyboardView?.showStatusMessage(message)
        mainHandler.removeCallbacks(resetStatusRunnable)
        mainHandler.postDelayed(resetStatusRunnable, STATUS_RESET_DELAY_MS)
    }

    companion object {
        private const val STATUS_RESET_DELAY_MS = 2500L
    }
}
