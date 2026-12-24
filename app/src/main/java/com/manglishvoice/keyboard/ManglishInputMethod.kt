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
 * Native Android system keyboard service for Manglish Voice (Phase 3).
 *
 * Phase 4 adds full editor session tracking, stale-callback guards, sensitive-field blocking,
 * and grapheme-safe deletion. Speech recognition arrives in Phase 5.
 */
class ManglishInputMethod : InputMethodService() {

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
        return view
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        mainHandler.removeCallbacks(resetStatusRunnable)
        keyboardView?.resetStatusMessage()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        mainHandler.removeCallbacks(resetStatusRunnable)
        keyboardView?.release()
        super.onFinishInputView(finishingInput)
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        keyboardView?.release()
        keyboardView = null
        super.onDestroy()
    }

    private fun handleKeyText(text: String) {
        val ic = currentInputConnection ?: return
        ic.commitText(text, 1)
    }

    private fun handleBackspace() {
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
            return
        }
        val deleted = ic.deleteSurroundingTextInCodePoints(1, 0)
        if (!deleted) {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
        }
    }

    private fun handleEnter() {
        val ic = currentInputConnection ?: return
        val info = currentInputEditorInfo
        val isMultiLine = info != null && (info.inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0
        if (isMultiLine) {
            ic.commitText("\n", 1)
            return
        }
        val actionHandled = sendDefaultEditorAction(true)
        if (!actionHandled) {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
        }
    }

    private fun handleMicClick() {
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
