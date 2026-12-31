package com.manglishvoice.keyboard

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.core.content.ContextCompat
import com.manglishvoice.MainActivity
import com.manglishvoice.R
import com.manglishvoice.data.preferences.AppPreferences
import com.manglishvoice.history.SqliteHistoryRepository
import com.manglishvoice.speech.AndroidSpeechEngine
import com.manglishvoice.speech.OfflineAvailability
import com.manglishvoice.speech.RecognitionMode
import com.manglishvoice.speech.RouteDecision
import com.manglishvoice.speech.SpeechEngine
import com.manglishvoice.speech.SpeechEngineState
import com.manglishvoice.speech.SpeechError
import com.manglishvoice.speech.SpeechModeRouter
import com.manglishvoice.speech.TinyAsrModelManager
import com.manglishvoice.speech.TinyAsrSpeechEngine
import com.manglishvoice.suggestions.BilingualSuggestionEngine
import com.manglishvoice.suggestions.EnglishDictionaryIndex
import com.manglishvoice.suggestions.SuggestionCandidate
import com.manglishvoice.suggestions.WordContext
import com.manglishvoice.suggestions.WordContextHelper
import com.manglishvoice.transliteration.ManglishPipeline

/**
 * Native Android system keyboard service for Manglish Voice.
 *
 * Connects Malayalam (ml-IN) speech recognition -> deterministic Malayalam-to-Manglish
 * transliteration -> safe, session-guarded `InputConnection.commitText()` directly into the
 * active text field without clipboard or confirmation steps.
 */
class ManglishInputMethod : InputMethodService() {

    private val sessionManager = EditorSessionManager()
    private val insertionGateway = TextInsertionGateway(sessionManager) {
        currentInputConnection?.let(::InputConnectionAdapter)
    }
    private val speechModeRouter = SpeechModeRouter()
    @Volatile
    private var englishDictionaryIndex: EnglishDictionaryIndex? = null
    private var currentEarlierWord: String? = null
    private val suggestionEngine = BilingualSuggestionEngine(
        personalWordsProvider = { appPreferences?.getPersonalDictionary().orEmpty() },
        usageCountsProvider = { appPreferences?.getWordUsageCounts().orEmpty() },
        englishIndexProvider = { englishDictionaryIndex }
    )
    private var audioManager: AudioManager? = null
    private var currentWordContext = WordContext(currentWord = "", previousWord = null)
    private var appPreferences: AppPreferences? = null
    private var historyRepository: SqliteHistoryRepository? = null
    private var currentInputType: Int = InputType.TYPE_NULL
    private var currentLayoutKind: InputLayoutKind = InputLayoutKind.TEXT
    private var lastSpaceTapMs: Long = 0L
    private val manglishPipeline = ManglishPipeline(
        isCorrectionEnabledProvider = { appPreferences?.isAutoCorrectionEnabled() ?: false }
    )

    private var speechEngine: SpeechEngine? = null
    private var tinyAsrSpeechEngine: TinyAsrSpeechEngine? = null
    private var activeSpeechEngine: SpeechEngine? = null
    private var voiceState: VoiceButtonState = VoiceButtonState.IDLE
    private var keyboardView: ManglishKeyboardView? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val resetStatusRunnable = Runnable {
        keyboardView?.resetStatusMessage()
    }

    override fun onCreate() {
        super.onCreate()
        appPreferences = AppPreferences(this)
        historyRepository = SqliteHistoryRepository(this)
        audioManager = getSystemService(AUDIO_SERVICE) as? AudioManager
        Thread({
            val loaded = EnglishDictionaryIndex.loadFromAssets(applicationContext)
            englishDictionaryIndex = loaded
            if (loaded != null) {
                mainHandler.post {
                    sessionManager.currentSession()?.takeIf { it.isActive }?.let(::refreshSuggestions)
                }
            }
        }, "EnglishDictLoader").apply {
            isDaemon = true
            start()
        }
        speechEngine = AndroidSpeechEngine(
            context = this,
            listener = ::onSpeechStateChanged,
            onAudioLevel = { level -> keyboardView?.setVoiceAudioLevel(level) }
        )
        val modelManager = TinyAsrModelManager(this)
        tinyAsrSpeechEngine = TinyAsrSpeechEngine(
            context = this,
            modelFile = modelManager.modelFile(),
            vadFile = modelManager.vadFile(),
            listener = ::onSpeechStateChanged,
            onAudioLevel = { level -> keyboardView?.setVoiceAudioLevel(level) }
        )
    }

    override fun onCreateInputView(): View {
        val view = ManglishKeyboardView(
            context = this,
            onKeyText = ::handleKeyText,
            onBackspace = ::handleBackspace,
            onEnter = ::handleEnter,
            onMicClick = ::handleMicClick,
            onCancelVoiceClick = ::handleCancelVoice,
            onSuggestionClick = ::handleSuggestionSelected,
            onSpaceClick = ::handleSpaceClick,
            onEmojiClick = ::handleEmojiClick,
            recentEmojisProvider = { appPreferences?.getRecentEmojis().orEmpty() },
            onKeyFeedback = ::performKeyFeedback,
            onCursorMove = ::handleCursorMove
        )
        keyboardView = view
        sessionManager.currentSession()?.let { applyVoicePolicy(it) }
        return view
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        cancelSpeechIfActive()
        startEditorSession(attribute)
        mainHandler.removeCallbacks(resetStatusRunnable)
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        cancelSpeechIfActive()
        val session = startEditorSession(info)
        mainHandler.removeCallbacks(resetStatusRunnable)
        keyboardView?.resetStatusMessage()
        applyVoicePolicy(session)
        lastSpaceTapMs = 0L
        keyboardView?.setNumberRowEnabled(appPreferences?.isNumberRowEnabled() ?: false)
        keyboardView?.setKeyboardHeight(appPreferences?.getKeyboardHeight() ?: com.manglishvoice.data.preferences.KeyboardHeight.STANDARD)
        currentLayoutKind = EditorClassifier.resolveLayoutKind(currentInputType)
        keyboardView?.setInputLayoutKind(currentLayoutKind)
        keyboardView?.setEditorAction(session.action)
        keyboardView?.resetToAlpha(computeAutoCap(session))
        refreshSuggestions(session)
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(
            oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd
        )
        val session = sessionManager.currentSession() ?: return
        if (session.isActive) {
            refreshSuggestions(session)
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        mainHandler.removeCallbacks(resetStatusRunnable)
        cancelSpeechIfActive()
        sessionManager.invalidate()
        keyboardView?.release()
        super.onFinishInputView(finishingInput)
    }

    override fun onFinishInput() {
        mainHandler.removeCallbacks(resetStatusRunnable)
        cancelSpeechIfActive()
        sessionManager.invalidate()
        super.onFinishInput()
    }

    override fun onWindowHidden() {
        mainHandler.removeCallbacks(resetStatusRunnable)
        cancelSpeechIfActive()
        sessionManager.invalidate()
        keyboardView?.release()
        super.onWindowHidden()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        speechEngine?.release()
        speechEngine = null
        tinyAsrSpeechEngine?.release()
        tinyAsrSpeechEngine = null
        activeSpeechEngine = null
        voiceState = VoiceButtonState.IDLE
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
        currentInputType = inputType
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
        keyboardView?.setVoiceButtonState(voiceState)
    }

    private fun cancelSpeechIfActive() {
        if (voiceState != VoiceButtonState.IDLE || activeSpeechEngine != null) {
            speechEngine?.cancel()
            tinyAsrSpeechEngine?.cancel()
            activeSpeechEngine = null
            voiceState = VoiceButtonState.IDLE
            keyboardView?.setVoiceButtonState(VoiceButtonState.IDLE)
        }
    }

    private fun onSpeechStateChanged(state: SpeechEngineState) {
        when (state) {
            SpeechEngineState.Idle -> {
                voiceState = VoiceButtonState.IDLE
                keyboardView?.setVoiceButtonState(VoiceButtonState.IDLE)
            }
            is SpeechEngineState.Listening -> {
                if (!sessionManager.isValid(state.sessionId)) {
                    cancelSpeechIfActive()
                    return
                }
                voiceState = VoiceButtonState.LISTENING
                keyboardView?.setVoiceButtonState(VoiceButtonState.LISTENING)
                mainHandler.removeCallbacks(resetStatusRunnable)
                keyboardView?.showStatusMessage(getString(R.string.kb_speech_listening))
            }
            is SpeechEngineState.Processing -> {
                if (!sessionManager.isValid(state.sessionId)) {
                    cancelSpeechIfActive()
                    return
                }
                voiceState = VoiceButtonState.PROCESSING
                keyboardView?.setVoiceButtonState(VoiceButtonState.PROCESSING)
                mainHandler.removeCallbacks(resetStatusRunnable)
                keyboardView?.showStatusMessage(getString(R.string.kb_speech_processing))
            }
            is SpeechEngineState.PartialResult -> {
                if (!sessionManager.isValid(state.sessionId)) {
                    cancelSpeechIfActive()
                    return
                }
                // Show brief live status without logging or inserting raw Malayalam yet.
                keyboardView?.showStatusMessage(getString(R.string.kb_speech_partial_notice))
            }
            is SpeechEngineState.FinalResult -> {
                voiceState = VoiceButtonState.IDLE
                keyboardView?.setVoiceButtonState(VoiceButtonState.IDLE)
                if (!sessionManager.isValid(state.sessionId)) {
                    return
                }
                handleVoiceFinalResult(state.sessionId, state.text)
            }
            is SpeechEngineState.Error -> {
                voiceState = VoiceButtonState.IDLE
                keyboardView?.setVoiceButtonState(VoiceButtonState.IDLE)
                if (!sessionManager.isValid(state.sessionId)) {
                    return
                }
                showTemporaryStatus(getString(speechErrorMessageRes(state.error)))
            }
        }
    }

    private fun handleVoiceFinalResult(sessionId: Long, malayalamText: String) {
        val converted = manglishPipeline.process(malayalamText)
        if (converted == null) {
            showTemporaryStatus(getString(R.string.kb_speech_err_no_speech))
            return
        }

        val charBeforeCursor = currentInputConnection
            ?.getTextBeforeCursor(1, 0)
            ?.lastOrNull()
        val textToInsert = manglishPipeline.formatForInsertion(converted.manglishText, charBeforeCursor)

        when (commitVoiceText(sessionId, textToInsert)) {
            InsertionResult.Inserted -> {
                if (appPreferences?.isHistoryEnabled() == true) {
                    runCatching {
                        historyRepository?.insert(
                            malayalamText = converted.malayalamText,
                            rawManglishText = converted.rawManglishText,
                            finalManglishText = converted.manglishText,
                            wasCorrected = converted.correctionApplied
                        )
                    }
                }
                showTemporaryStatus(getString(R.string.kb_speech_inserted_notice))
            }
            InsertionResult.StaleSession -> Unit
            InsertionResult.EmptyText -> showTemporaryStatus(getString(R.string.kb_speech_err_no_speech))
            InsertionResult.NoConnection,
            InsertionResult.Deleted,
            is InsertionResult.Failed -> showTemporaryStatus(getString(R.string.kb_speech_err_insert))
        }
    }

    private fun speechErrorMessageRes(error: SpeechError): Int = when (error) {
        SpeechError.PermissionDenied -> R.string.kb_speech_err_permission
        SpeechError.RecognizerUnavailable -> R.string.kb_speech_err_unavailable
        SpeechError.AudioBusy -> R.string.kb_speech_err_busy
        SpeechError.NoSpeech -> R.string.kb_speech_err_no_speech
        SpeechError.NetworkError -> R.string.kb_speech_err_network
        SpeechError.Timeout -> R.string.kb_speech_err_timeout
        SpeechError.LanguageUnsupported -> R.string.kb_speech_err_language
        SpeechError.AudioError,
        SpeechError.ClientError,
        SpeechError.ServerError,
        is SpeechError.Unknown -> R.string.kb_speech_err_generic
    }

    private fun handleKeyText(text: String) {
        val session = sessionManager.currentSession() ?: return
        if (!session.isActive) return
        if (text == "." &&
            (currentLayoutKind == InputLayoutKind.DECIMAL ||
                currentLayoutKind == InputLayoutKind.DECIMAL_SIGNED)
        ) {
            val before = insertionGateway.readTextBeforeCursor(session.sessionId)?.toString()
            if (!EditorClassifier.canInsertDecimalSeparator(before)) {
                return
            }
        }
        lastSpaceTapMs = 0L
        insertionGateway.commitText(session.sessionId, text)
        refreshSuggestions(session)
        if (text == "." || text == "!" || text == "?") {
            keyboardView?.applyAutoCap(computeAutoCap(session))
        }
    }

    private fun handleSpaceClick() {
        val session = sessionManager.currentSession() ?: return
        if (!session.isActive) return
        val now = android.os.SystemClock.uptimeMillis()
        val before = insertionGateway.readTextBeforeCursor(session.sessionId)?.toString()
        val convertToPeriod = DoubleSpacePeriodHelper.shouldConvert(
            enabled = appPreferences?.isDoubleSpacePeriodEnabled() ?: true,
            isSensitive = session.isSensitive,
            nowMs = now,
            lastSpaceMs = lastSpaceTapMs,
            textBeforeCursor = before
        )
        if (convertToPeriod) {
            insertionGateway.replaceWordBeforeCursor(
                sessionId = session.sessionId,
                currentWordLength = 1,
                replacement = ".",
                appendSpace = true
            )
            lastSpaceTapMs = 0L
        } else {
            insertionGateway.commitText(session.sessionId, " ")
            lastSpaceTapMs = now
        }
        keyboardView?.applyAutoCap(computeAutoCap(session))
        refreshSuggestions(session)
    }

    private fun handleEmojiClick(emoji: String) {
        val session = sessionManager.currentSession() ?: return
        if (!session.isActive) return
        lastSpaceTapMs = 0L
        insertionGateway.commitText(session.sessionId, emoji)
        if (!session.isSensitive) {
            appPreferences?.recordRecentEmoji(emoji)
        }
        refreshSuggestions(session)
    }

    private fun handleCursorMove(deltaSteps: Int) {
        if (deltaSteps == 0) return
        val session = sessionManager.currentSession() ?: return
        if (!session.isActive) return
        val keyCode = if (deltaSteps < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
        repeat(kotlin.math.abs(deltaSteps).coerceAtMost(8)) {
            sendDownUpKeyEvents(keyCode)
        }
    }

    private fun performKeyFeedback() {
        val view = keyboardView ?: return
        if (appPreferences?.isHapticFeedbackEnabled() == true) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
        if (appPreferences?.isKeypressSoundEnabled() == true) {
            audioManager?.playSoundEffect(AudioManager.FX_KEY_CLICK, -1f)
        }
    }

    private fun computeAutoCap(session: EditorSession): Boolean {
        if (!session.isActive || session.isSensitive) return false
        val before = insertionGateway.readTextBeforeCursor(session.sessionId)?.toString()
        return EditorClassifier.shouldAutoCapitalize(currentInputType, before)
    }

    private fun handleSuggestionSelected(candidate: SuggestionCandidate) {
        val session = sessionManager.currentSession() ?: return
        if (!session.isActive || session.isSensitive) return
        val wordLen = currentWordContext.currentWord.length
        insertionGateway.replaceWordBeforeCursor(
            sessionId = session.sessionId,
            currentWordLength = wordLen,
            replacement = candidate.text,
            appendSpace = true
        )
        if (!session.isSensitive) {
            appPreferences?.recordWordSelection(candidate.text)
        }
        refreshSuggestions(session)
    }

    private fun handleCancelVoice() {
        cancelSpeechIfActive()
        keyboardView?.resetStatusMessage()
        sessionManager.currentSession()?.takeIf { it.isActive }?.let(::refreshSuggestions)
    }

    private fun refreshSuggestions(session: EditorSession) {
        if (!session.isActive || session.isSensitive || appPreferences?.isSuggestionsEnabled() == false) {
            currentWordContext = WordContext("", null)
            keyboardView?.showSuggestions(emptyList())
            return
        }
        val beforeCursor = insertionGateway.readTextBeforeCursor(session.sessionId)
        val ctx = WordContextHelper.extract(beforeCursor)
        currentWordContext = ctx
        val earlier = beforeCursor?.toString()
            ?.trimEnd()
            ?.split(Regex("\\s+"))
            ?.let { parts -> if (parts.size >= 2) parts[parts.size - 2] else null }
        currentEarlierWord = earlier
        val candidates = suggestionEngine.suggestWithContext(
            currentWord = ctx.currentWord,
            previousWord = ctx.previousWord,
            earlierWord = currentEarlierWord,
            maxResults = 6
        )
        keyboardView?.showSuggestions(candidates)
    }

    private fun handleBackspace() {
        val session = sessionManager.currentSession() ?: return
        if (!session.isActive) return
        lastSpaceTapMs = 0L
        val result = insertionGateway.deleteBeforeCursor(session.sessionId)
        if (result is InsertionResult.Failed && sessionManager.isValid(session.sessionId)) {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
        }
        keyboardView?.applyAutoCap(computeAutoCap(session))
        refreshSuggestions(session)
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

        if (voiceState == VoiceButtonState.LISTENING) {
            (activeSpeechEngine ?: speechEngine)?.stop()
            return
        }
        if (voiceState == VoiceButtonState.PROCESSING) {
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

        val mode = appPreferences?.getRecognitionMode() ?: RecognitionMode.AUTO
        val onlineEngine = speechEngine ?: return
        val offlineEngine = tinyAsrSpeechEngine
        val onlineAvailable = onlineEngine.isAvailable()

        if (offlineEngine != null && offlineEngine.isOnDeviceAvailable()) {
            val decision = speechModeRouter.resolve(
                mode = mode,
                isOnlineAvailable = onlineAvailable,
                offlineAvailability = OfflineAvailability.Available("tinyasr-ml")
            )
            when (decision) {
                is RouteDecision.UseOffline -> {
                    activeSpeechEngine = offlineEngine
                    offlineEngine.start(session.sessionId, SpeechEngine.DEFAULT_LOCALE)
                    return
                }
                RouteDecision.UseOnline -> {
                    activeSpeechEngine = onlineEngine
                    onlineEngine.start(session.sessionId, SpeechEngine.DEFAULT_LOCALE)
                    return
                }
                is RouteDecision.Blocked -> {
                    showTemporaryStatus(getString(speechErrorMessageRes(decision.error)))
                    return
                }
            }
        }

        if (mode == RecognitionMode.OFFLINE) {
            onlineEngine.checkOfflineSupport(SpeechEngine.DEFAULT_LOCALE) { offlineStatus ->
                val decision = speechModeRouter.resolve(mode, onlineAvailable, offlineStatus)
                when (decision) {
                    is RouteDecision.UseOffline -> {
                        activeSpeechEngine = onlineEngine
                        onlineEngine.start(session.sessionId, SpeechEngine.DEFAULT_LOCALE)
                    }
                    is RouteDecision.Blocked,
                    RouteDecision.UseOnline ->
                        showTemporaryStatus(getString(R.string.kb_speech_err_offline_unavailable))
                }
            }
            return
        }

        val route = speechModeRouter.resolve(
            mode = mode,
            isOnlineAvailable = onlineAvailable,
            offlineAvailability = OfflineAvailability.ModelNotInstalled
        )
        when (route) {
            RouteDecision.UseOnline -> {
                activeSpeechEngine = onlineEngine
                onlineEngine.start(session.sessionId, SpeechEngine.DEFAULT_LOCALE)
            }
            is RouteDecision.UseOffline -> {
                activeSpeechEngine = offlineEngine ?: onlineEngine
                (offlineEngine ?: onlineEngine).start(session.sessionId, SpeechEngine.DEFAULT_LOCALE)
            }
            is RouteDecision.Blocked ->
                showTemporaryStatus(getString(speechErrorMessageRes(route.error)))
        }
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
