package com.manglishvoice.keyboard

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.manglishvoice.R
import com.manglishvoice.data.preferences.KeyboardHeight
import com.manglishvoice.suggestions.SuggestionCandidate
import com.manglishvoice.suggestions.SuggestionLanguage

/**
 * Visual states for the toolbar voice action button.
 */
enum class VoiceButtonState {
    IDLE,
    LISTENING,
    PROCESSING
}

/**
 * Lightweight native View QWERTY keyboard for Manglish Voice.
 * Uses standard Android Views instead of Compose for fast IME startup and low memory overhead.
 */
@SuppressLint("ViewConstructor")
class ManglishKeyboardView(
    context: Context,
    private val onKeyText: (String) -> Unit,
    private val onBackspace: () -> Unit,
    private val onEnter: () -> Unit,
    private val onMicClick: () -> Unit,
    private val onCancelVoiceClick: () -> Unit = {},
    private val onSuggestionClick: (SuggestionCandidate) -> Unit = {},
    private val onSpaceClick: () -> Unit = { onKeyText(" ") },
    private val onEmojiClick: (String) -> Unit = { onKeyText(it) },
    private val recentEmojisProvider: () -> List<String> = { emptyList() },
    private val onKeyFeedback: () -> Unit = {},
    private val onCursorMove: (Int) -> Unit = {}
) : LinearLayout(context) {

    private var state = KeyboardState()
    private var currentEditorAction: EditorAction = EditorAction.NONE
    private var currentLayoutKind: InputLayoutKind = InputLayoutKind.TEXT
    private var isEmojiPickerOpen: Boolean = false
    private var selectedEmojiCategory: EmojiCategory = EmojiCategory.SMILEYS
    private var showNumberRow: Boolean = false
    private var keyboardHeight: KeyboardHeight = KeyboardHeight.STANDARD
    private val mainHandler = Handler(Looper.getMainLooper())
    private var statusView: TextView? = null
    private var suggestionScroll: HorizontalScrollView? = null
    private var suggestionContainer: LinearLayout? = null
    private var cancelButtonView: TextView? = null
    private var micButtonView: LinearLayout? = null
    private var micTextView: TextView? = null
    private var isVoiceAllowed: Boolean = true
    private var voiceButtonState: VoiceButtonState = VoiceButtonState.IDLE
    private var currentSuggestions: List<SuggestionCandidate> = emptyList()
    private var isShowingTemporaryStatus: Boolean = false
    private val keysContainer: LinearLayout
    private val toolbarView: LinearLayout
    private val voicePanelView: LinearLayout
    private var voiceLangView: TextView? = null
    private var voiceStatusView: TextView? = null
    private var voiceActionButton: LinearLayout? = null
    private var voiceActionIcon: ImageView? = null
    private var voiceWaveformView: VoiceWaveformView? = null
    private val letterButtons = mutableListOf<TextView>()
    private var shiftButton: ImageView? = null
    private var modeButton: TextView? = null

    private var isBackspaceHeld = false
    private val backspaceRepeatRunnable = object : Runnable {
        override fun run() {
            if (!isBackspaceHeld) return
            onBackspace()
            mainHandler.postDelayed(this, BACKSPACE_REPEAT_INTERVAL_MS)
        }
    }

    init {
        orientation = VERTICAL
        setBackgroundColor(ContextCompat.getColor(context, R.color.kb_background))
        val baseBottomPad = dp(8)
        setPadding(0, 0, 0, baseBottomPad)
        // Android 15/16 enforce edge-to-edge on IME windows; add the system nav/gesture bar inset
        // so the Spacebar row stays cleanly above the gesture pill.
        ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
            val reportedBottom = insets.getInsetsIgnoringVisibility(
                WindowInsetsCompat.Type.navigationBars() or
                    WindowInsetsCompat.Type.mandatorySystemGestures()
            ).bottom
            val bottomInset = if (reportedBottom > 0) reportedBottom else fallbackNavBarHeightPx()
            view.setPadding(0, 0, 0, baseBottomPad + bottomInset)
            insets
        }
        addOnAttachStateChangeListener(object : OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                ViewCompat.requestApplyInsets(v)
            }
            override fun onViewDetachedFromWindow(v: View) = Unit
        })

        val toolbar = buildToolbar()
        toolbarView = toolbar
        addView(toolbar)

        keysContainer = LinearLayout(context).apply {
            orientation = VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            setPadding(dp(4), dp(6), dp(4), 0)
        }
        addView(keysContainer)

        voicePanelView = buildVoiceRecordingPanel()
        addView(voicePanelView)

        renderKeys()
    }

    fun showStatusMessage(message: String) {
        isShowingTemporaryStatus = true
        statusView?.text = message
        statusView?.visibility = VISIBLE
        suggestionScroll?.visibility = GONE
        if (voiceButtonState != VoiceButtonState.IDLE) {
            voiceStatusView?.text = message
        }
    }

    /**
     * Feeds a normalized live microphone amplitude (`0f..1f`) into the dotted-matrix waveform.
     */
    fun setVoiceAudioLevel(level: Float) {
        voiceWaveformView?.setAudioLevel(level)
    }

    fun resetStatusMessage() {
        isShowingTemporaryStatus = false
        statusView?.text = context.getString(R.string.kb_toolbar_title)
        renderToolbarContent()
    }

    /**
     * Updates the unified English + Manglish suggestion strip without hiding the mic button.
     */
    fun showSuggestions(suggestions: List<SuggestionCandidate>) {
        currentSuggestions = suggestions
        renderSuggestionChips()
        if (!isShowingTemporaryStatus && voiceButtonState == VoiceButtonState.IDLE) {
            renderToolbarContent()
        }
    }

    private fun renderToolbarContent() {
        val showChips = isVoiceAllowed &&
            voiceButtonState == VoiceButtonState.IDLE &&
            !isShowingTemporaryStatus &&
            currentSuggestions.isNotEmpty()
        suggestionScroll?.visibility = if (showChips) VISIBLE else GONE
        statusView?.visibility = if (showChips) GONE else VISIBLE
    }

    private fun renderSuggestionChips() {
        val container = suggestionContainer ?: return
        container.removeAllViews()
        currentSuggestions.forEach { candidate ->
            val chip = TextView(context).apply {
                text = candidate.text
                setTextColor(ContextCompat.getColor(context, R.color.kb_key_text))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = Typeface.create(
                    Typeface.DEFAULT,
                    if (candidate.language == SuggestionLanguage.MANGLISH) Typeface.BOLD else Typeface.NORMAL
                )
                background = ContextCompat.getDrawable(context, R.drawable.keyboard_suggestion_chip_bg)
                setPadding(dp(12), dp(6), dp(12), dp(6))
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                maxLines = 1
                val langDesc = when (candidate.language) {
                    SuggestionLanguage.ENGLISH -> context.getString(R.string.kb_cd_suggestion_en)
                    SuggestionLanguage.MANGLISH -> context.getString(R.string.kb_cd_suggestion_ml)
                    SuggestionLanguage.UNKNOWN -> ""
                }
                contentDescription = if (langDesc.isNotEmpty()) "${candidate.text}, $langDesc" else candidate.text
                layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, dp(34)).apply {
                    marginEnd = dp(6)
                }
                setOnClickListener { onSuggestionClick(candidate) }
            }
            container.addView(chip)
        }
        suggestionScroll?.scrollTo(0, 0)
    }

    fun setVoiceEnabled(enabled: Boolean) {
        isVoiceAllowed = enabled
        if (!enabled) {
            voiceButtonState = VoiceButtonState.IDLE
        }
        renderVoiceButton()
    }

    fun setVoiceButtonState(state: VoiceButtonState) {
        voiceButtonState = state
        renderVoiceButton()
    }

    /**
     * Switches the keyboard automatically to match the active editor's `EditorInfo.inputType`.
     */
    fun setInputLayoutKind(kind: InputLayoutKind) {
        if (currentLayoutKind != kind) {
            currentLayoutKind = kind
            isEmojiPickerOpen = false
            renderKeys()
        }
    }

    /**
     * Updates the bottom-right Enter/action key label & accessibility description to match the
     * active editor's `EditorInfo` IME option.
     */
    fun setEditorAction(action: EditorAction) {
        if (currentEditorAction != action) {
            currentEditorAction = action
            renderKeys()
        }
    }

    /**
     * Resets the layout to QWERTY and applies initial capitalization without disrupting voice UI.
     */
    fun resetToAlpha(shouldCapitalize: Boolean) {
        val wasEmoji = isEmojiPickerOpen
        isEmojiPickerOpen = false
        val updated = state.resetToAlpha(shouldCapitalize)
        if (wasEmoji || updated != state) {
            val modeChanged = wasEmoji || updated.mode != state.mode
            state = updated
            if (modeChanged) renderKeys() else updateShiftVisuals()
        }
    }

    /**
     * Updates Shift state (for sentence/word auto-capitalization) without overriding Caps Lock.
     */
    fun applyAutoCap(shouldCapitalize: Boolean) {
        val updated = state.applyAutoCap(shouldCapitalize)
        if (updated != state) {
            state = updated
            updateShiftVisuals()
        }
    }

    /**
     * Enables or hides the permanent 1–0 number row above QWERTY.
     */
    fun setNumberRowEnabled(enabled: Boolean) {
        if (showNumberRow != enabled) {
            showNumberRow = enabled
            renderKeys()
        }
    }

    /**
     * Scales key row height immediately according to the user's selected preset.
     */
    fun setKeyboardHeight(height: KeyboardHeight) {
        if (keyboardHeight != height) {
            keyboardHeight = height
            renderKeys()
        }
    }

    private fun renderVoiceButton() {
        val mic = micButtonView ?: return
        val label = micTextView ?: return
        val cancel = cancelButtonView
        if (!isVoiceAllowed) {
            mic.isEnabled = false
            mic.isClickable = false
            mic.alpha = 0.35f
            mic.background = ContextCompat.getDrawable(context, R.drawable.keyboard_key_mic_bg)
            label.text = context.getString(R.string.kb_mic_label)
            mic.contentDescription = context.getString(R.string.kb_mic_disabled_sensitive)
            cancel?.visibility = GONE
            renderToolbarContent()
            return
        }

        when (voiceButtonState) {
            VoiceButtonState.IDLE -> {
                mic.isEnabled = true
                mic.isClickable = true
                mic.alpha = 1f
                mic.background = ContextCompat.getDrawable(context, R.drawable.keyboard_key_mic_bg)
                label.text = context.getString(R.string.kb_mic_label)
                mic.contentDescription = context.getString(R.string.kb_cd_mic)
                cancel?.visibility = GONE
                showNormalKeyboardArea()
            }
            VoiceButtonState.LISTENING -> {
                mic.isEnabled = true
                mic.isClickable = true
                mic.alpha = 1f
                mic.background = ContextCompat.getDrawable(context, R.drawable.keyboard_key_stop_bg)
                label.text = context.getString(R.string.kb_stop_label)
                mic.contentDescription = context.getString(R.string.kb_cd_stop)
                cancel?.visibility = VISIBLE
                showVoiceRecordingPanel(isProcessing = false)
            }
            VoiceButtonState.PROCESSING -> {
                mic.isEnabled = false
                mic.isClickable = false
                mic.alpha = 0.7f
                mic.background = ContextCompat.getDrawable(context, R.drawable.keyboard_key_mic_bg)
                label.text = context.getString(R.string.kb_processing_label)
                mic.contentDescription = context.getString(R.string.kb_cd_processing)
                cancel?.visibility = GONE
                showVoiceRecordingPanel(isProcessing = true)
            }
        }
        renderToolbarContent()
    }

    private fun showNormalKeyboardArea() {
        voiceWaveformView?.setMode(VoiceWaveformView.Mode.IDLE)
        voicePanelView.visibility = GONE
        setBackgroundColor(ContextCompat.getColor(context, R.color.kb_background))
        toolbarView.visibility = VISIBLE
        keysContainer.visibility = VISIBLE
    }

    private fun showVoiceRecordingPanel(isProcessing: Boolean) {
        // Lock the voice panel height to match the normal keyboard so the host app never jumps.
        if (voicePanelView.visibility != VISIBLE) {
            val currentContentHeight = toolbarView.height + keysContainer.height
            val targetHeight = if (currentContentHeight > 0) currentContentHeight else dp(256)
            voicePanelView.layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, targetHeight)
        }
        setBackgroundColor(ContextCompat.getColor(context, R.color.kb_voice_panel_bg))
        toolbarView.visibility = GONE
        keysContainer.visibility = GONE
        voicePanelView.visibility = VISIBLE

        val actionBtn = voiceActionButton
        val actionIcon = voiceActionIcon
        if (isProcessing) {
            voiceLangView?.alpha = 0.5f
            voiceStatusView?.text = context.getString(R.string.kb_speech_processing)
            actionBtn?.isEnabled = false
            actionBtn?.isClickable = false
            actionBtn?.background = ContextCompat.getDrawable(
                context,
                R.drawable.keyboard_voice_processing_bg
            )
            actionBtn?.contentDescription = context.getString(R.string.kb_cd_processing)
            actionIcon?.setImageResource(R.drawable.ic_mic)
            actionIcon?.imageTintList = ColorStateList.valueOf(
                ContextCompat.getColor(context, R.color.kb_voice_processing_icon)
            )
            voiceWaveformView?.setMode(VoiceWaveformView.Mode.PROCESSING)
        } else {
            voiceLangView?.alpha = 1f
            voiceStatusView?.text = context.getString(R.string.kb_speech_listening)
            actionBtn?.isEnabled = true
            actionBtn?.isClickable = true
            actionBtn?.background = ContextCompat.getDrawable(
                context,
                R.drawable.keyboard_voice_stop_bg
            )
            actionBtn?.contentDescription = context.getString(R.string.kb_cd_stop)
            actionIcon?.setImageResource(R.drawable.ic_stop_square)
            actionIcon?.imageTintList = ColorStateList.valueOf(
                ContextCompat.getColor(context, R.color.kb_on_accent)
            )
            voiceWaveformView?.setMode(VoiceWaveformView.Mode.LISTENING)
        }
    }

    private fun buildVoiceRecordingPanel(): LinearLayout {
        val panel = LinearLayout(context).apply {
            orientation = VERTICAL
            visibility = GONE
            setBackgroundColor(ContextCompat.getColor(context, R.color.kb_voice_panel_bg))
            setPadding(dp(16), dp(14), dp(16), dp(16))
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(256))
        }

        // Top control row: circular Cancel (X) · Malayalam (ml-IN) · rounded Stop/Processing pill
        val topRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(44))
        }

        val cancelCircle = ImageView(context).apply {
            setImageResource(R.drawable.ic_close_x)
            scaleType = ImageView.ScaleType.CENTER
            imageTintList = ColorStateList.valueOf(
                ContextCompat.getColor(context, R.color.kb_voice_cancel_icon)
            )
            background = ContextCompat.getDrawable(context, R.drawable.keyboard_voice_cancel_bg)
            isClickable = true
            isFocusable = true
            contentDescription = context.getString(R.string.kb_cd_cancel)
            elevation = dp(1).toFloat()
            layoutParams = LayoutParams(dp(40), dp(40))
            setOnClickListener {
                onKeyFeedback()
                onCancelVoiceClick()
            }
        }
        topRow.addView(cancelCircle)

        val langLabel = TextView(context).apply {
            text = context.getString(R.string.kb_voice_lang_label)
            gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(context, R.color.kb_key_text))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            maxLines = 1
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(20)
            }
        }
        voiceLangView = langLabel
        topRow.addView(langLabel)

        val actionPill = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            background = ContextCompat.getDrawable(context, R.drawable.keyboard_voice_stop_bg)
            isClickable = true
            isFocusable = true
            contentDescription = context.getString(R.string.kb_cd_stop)
            layoutParams = LayoutParams(dp(60), dp(40))
            setOnClickListener {
                onKeyFeedback()
                onMicClick()
            }
        }
        val actionIcon = ImageView(context).apply {
            setImageResource(R.drawable.ic_stop_square)
            imageTintList = ColorStateList.valueOf(
                ContextCompat.getColor(context, R.color.kb_on_accent)
            )
            layoutParams = LayoutParams(dp(18), dp(18))
        }
        actionPill.addView(actionIcon)
        voiceActionButton = actionPill
        voiceActionIcon = actionIcon
        topRow.addView(actionPill)

        panel.addView(topRow)

        // Braided dotted-matrix audio visualizer driven by real mic amplitude
        val wave = VoiceWaveformView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f).apply {
                topMargin = dp(12)
                bottomMargin = dp(8)
            }
        }
        voiceWaveformView = wave
        panel.addView(wave)

        // Bottom centered status label (no timer, matching the reference video)
        val statusLabel = TextView(context).apply {
            text = context.getString(R.string.kb_speech_listening)
            gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(context, R.color.kb_status_text))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            maxLines = 1
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(12)
            }
        }
        voiceStatusView = statusLabel
        panel.addView(statusLabel)

        return panel
    }

    fun release() {
        stopBackspaceRepeat()
        voiceWaveformView?.setMode(VoiceWaveformView.Mode.IDLE)
        mainHandler.removeCallbacksAndMessages(null)
    }

    override fun onDetachedFromWindow() {
        stopBackspaceRepeat()
        super.onDetachedFromWindow()
    }

    private fun buildToolbar(): LinearLayout {
        val toolbar = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(ContextCompat.getColor(context, R.color.kb_toolbar_bg))
            setPadding(dp(12), dp(6), dp(12), dp(6))
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(48))
        }

        val label = TextView(context).apply {
            text = context.getString(R.string.kb_toolbar_title)
            setTextColor(ContextCompat.getColor(context, R.color.kb_status_text))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
            maxLines = 1
        }
        statusView = label
        toolbar.addView(label)

        val scroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            visibility = GONE
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(8)
            }
        }
        val chipsRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
        }
        scroll.addView(chipsRow)
        suggestionScroll = scroll
        suggestionContainer = chipsRow
        toolbar.addView(scroll)

        val cancelBtn = TextView(context).apply {
            text = context.getString(R.string.kb_cancel_label)
            setTextColor(ContextCompat.getColor(context, R.color.kb_status_text))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            gravity = Gravity.CENTER
            background = ContextCompat.getDrawable(context, R.drawable.keyboard_key_special_bg)
            setPadding(dp(12), dp(6), dp(12), dp(6))
            isClickable = true
            isFocusable = true
            visibility = GONE
            contentDescription = context.getString(R.string.kb_cd_cancel)
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, dp(36)).apply {
                marginEnd = dp(6)
            }
            setOnClickListener { onCancelVoiceClick() }
        }
        cancelButtonView = cancelBtn
        toolbar.addView(cancelBtn)

        val micButton = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            background = ContextCompat.getDrawable(context, R.drawable.keyboard_key_mic_bg)
            setPadding(dp(14), dp(6), dp(16), dp(6))
            isClickable = true
            isFocusable = true
            contentDescription = context.getString(R.string.kb_cd_mic)
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, dp(36))
            setOnClickListener { onMicClick() }
        }

        val micIcon = ImageView(context).apply {
            setImageResource(R.drawable.ic_mic)
            imageTintList = ColorStateList.valueOf(
                ContextCompat.getColor(context, R.color.kb_on_accent)
            )
            layoutParams = LayoutParams(dp(18), dp(18)).apply {
                marginEnd = dp(6)
            }
        }
        val micText = TextView(context).apply {
            text = context.getString(R.string.kb_mic_label)
            setTextColor(ContextCompat.getColor(context, R.color.kb_on_accent))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        micButton.addView(micIcon)
        micButton.addView(micText)
        micButtonView = micButton
        micTextView = micText
        toolbar.addView(micButton)

        return toolbar
    }

    private fun renderKeys() {
        keysContainer.removeAllViews()
        letterButtons.clear()
        shiftButton = null
        modeButton = null

        if (isEmojiPickerOpen) {
            renderEmojiPicker()
            return
        }

        when (currentLayoutKind) {
            InputLayoutKind.PHONE -> {
                renderPhoneKeypad()
                return
            }
            InputLayoutKind.NUMBER,
            InputLayoutKind.DECIMAL,
            InputLayoutKind.SIGNED_NUMBER,
            InputLayoutKind.DECIMAL_SIGNED,
            InputLayoutKind.DATETIME,
            InputLayoutKind.PIN -> {
                renderNumericKeypad(currentLayoutKind)
                return
            }
            InputLayoutKind.TEXT,
            InputLayoutKind.EMAIL,
            InputLayoutKind.URL,
            InputLayoutKind.PASSWORD -> Unit
        }

        val (row1Keys, row2Keys, row3Keys) = state.currentRows()

        // Optional permanent number row on ALPHA layout
        if (state.mode == KeyboardMode.ALPHA && showNumberRow) {
            keysContainer.addView(buildNumberRow())
        }

        // Row 1
        keysContainer.addView(buildCharacterRow(row1Keys, sidePaddingDp = 0))

        // Row 2 (slightly inset for alpha layout)
        val row2Inset = if (state.mode == KeyboardMode.ALPHA) 16 else 0
        keysContainer.addView(buildCharacterRow(row2Keys, sidePaddingDp = row2Inset))

        // Row 3: Shift (alpha only) + keys + Backspace
        val row3 = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = rowLayoutParams()
        }

        if (state.mode == KeyboardMode.ALPHA) {
            val shift = buildIconKey(
                iconRes = R.drawable.ic_shift,
                contentDesc = context.getString(R.string.kb_cd_shift),
                weight = 1.5f
            ) {
                state = state.onShiftTapped()
                updateShiftVisuals()
            }
            shiftButton = shift
            row3.addView(shift)
        } else {
            val moreToggle = buildTextKey(
                label = context.getString(
                    if (state.mode == KeyboardMode.SYMBOLS) R.string.kb_key_symbols_more
                    else R.string.kb_key_symbols
                ),
                weight = 1.5f,
                isSpecial = true,
                textSizeSp = 13f
            ) {
                state = state.onToggleMoreSymbols()
                renderKeys()
            }.apply {
                contentDescription = context.getString(
                    if (state.mode == KeyboardMode.SYMBOLS) R.string.kb_cd_symbols_more
                    else R.string.kb_cd_symbols_back
                )
            }
            row3.addView(moreToggle)
        }

        row3Keys.forEach { key ->
            val keyView = buildTextKey(
                label = state.resolveKeyText(key),
                weight = 1f,
                isSpecial = false
            ) {
                handleCharacterKey(key)
            }
            if (state.mode == KeyboardMode.ALPHA) {
                keyView.tag = key
                letterButtons.add(keyView)
            }
            row3.addView(keyView)
        }

        val backspace = buildBackspaceKey(weight = 1.5f)
        row3.addView(backspace)
        keysContainer.addView(row3)

        // Row 4: Mode toggle + , + Space + . + Enter
        val row4 = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = rowLayoutParams()
        }

        val modeToggle = buildTextKey(
            label = context.getString(
                if (state.mode == KeyboardMode.ALPHA) R.string.kb_key_symbols else R.string.kb_key_alpha
            ),
            weight = 1.5f,
            isSpecial = true,
            textSizeSp = 13f
        ) {
            state = state.onToggleMode()
            renderKeys()
        }.apply {
            contentDescription = context.getString(
                if (state.mode == KeyboardMode.ALPHA) R.string.kb_cd_symbols else R.string.kb_cd_alpha
            )
        }
        modeButton = modeToggle
        row4.addView(modeToggle)

        val leftPunct = when (currentLayoutKind) {
            InputLayoutKind.EMAIL -> "@"
            InputLayoutKind.URL -> "/"
            else -> ","
        }
        row4.addView(buildTextKey(label = leftPunct, weight = 1f, isSpecial = true) {
            onKeyText(leftPunct)
        })

        row4.addView(
            buildTextKey(
                label = context.getString(R.string.kb_key_emoji),
                weight = 1f,
                isSpecial = true,
                textSizeSp = 17f
            ) {
                isEmojiPickerOpen = true
                val recents = recentEmojisProvider()
                if (selectedEmojiCategory == EmojiCategory.RECENT && recents.isEmpty()) {
                    selectedEmojiCategory = EmojiCategory.SMILEYS
                }
                renderKeys()
            }.apply {
                contentDescription = context.getString(R.string.kb_cd_emoji)
            }
        )

        row4.addView(buildSpacebarKey(weight = 3.5f))

        row4.addView(buildTextKey(label = ".", weight = 1f, isSpecial = true) {
            onKeyText(".")
        })

        row4.addView(buildEnterActionKey())

        keysContainer.addView(row4)
        updateShiftVisuals()
    }

    private fun buildNumberRow(): LinearLayout {
        val row = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(
                LayoutParams.MATCH_PARENT,
                dp((keyboardHeight.keyRowDp - 6).coerceAtLeast(36))
            ).apply {
                topMargin = dp(2)
                bottomMargin = dp(2)
            }
        }
        KeyboardLayout.SYMBOLS_ROW_1.forEach { digit ->
            row.addView(
                buildTextKey(
                    label = digit,
                    weight = 1f,
                    isSpecial = true,
                    textSizeSp = 15f
                ) {
                    onKeyText(digit)
                }
            )
        }
        return row
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildSpacebarKey(weight: Float): TextView {
        val stepPx = dp(18).coerceAtLeast(1)
        var startX = 0f
        var lastStep = 0
        var dragged = false
        return TextView(context).apply {
            text = context.getString(R.string.kb_key_space)
            gravity = Gravity.CENTER
            contentDescription = context.getString(R.string.kb_cd_space)
            setTextColor(ContextCompat.getColor(context, R.color.kb_status_text))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            background = ContextCompat.getDrawable(context, R.drawable.keyboard_key_bg)
            isClickable = true
            isFocusable = true
            layoutParams = keyLayoutParams(weight)
            setOnTouchListener { view, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        view.isPressed = true
                        startX = event.x
                        lastStep = 0
                        dragged = false
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val deltaX = event.x - startX
                        val step = (deltaX / stepPx).toInt()
                        if (step != lastStep) {
                            val diff = step - lastStep
                            lastStep = step
                            dragged = true
                            onCursorMove(diff)
                        }
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        view.isPressed = false
                        if (!dragged) {
                            onKeyFeedback()
                            onSpaceClick()
                        }
                        true
                    }
                    MotionEvent.ACTION_CANCEL -> {
                        view.isPressed = false
                        true
                    }
                    else -> false
                }
            }
        }
    }

    private fun renderNumericKeypad(kind: InputLayoutKind) {
        val sideTopKey = when (kind) {
            InputLayoutKind.SIGNED_NUMBER,
            InputLayoutKind.DECIMAL_SIGNED -> "-"
            InputLayoutKind.DATETIME -> "/"
            else -> "-"
        }
        val sideMidKey = when (kind) {
            InputLayoutKind.DECIMAL,
            InputLayoutKind.DECIMAL_SIGNED -> "."
            InputLayoutKind.DATETIME -> ":"
            else -> ","
        }
        val bottomLeftKey = when (kind) {
            InputLayoutKind.DECIMAL,
            InputLayoutKind.DECIMAL_SIGNED -> ","
            InputLayoutKind.DATETIME -> "-"
            InputLayoutKind.PIN -> ""
            else -> "."
        }
        val bottomRightKey = when (kind) {
            InputLayoutKind.PIN -> ""
            else -> " "
        }

        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9")
        )
        rows.forEachIndexed { idx, digits ->
            val row = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = keypadRowLayoutParams()
            }
            digits.forEach { d ->
                row.addView(buildTextKey(label = d, weight = 1f, isSpecial = false, textSizeSp = 22f) {
                    onKeyText(d)
                })
            }
            when (idx) {
                0 -> row.addView(buildBackspaceKey(weight = 1f))
                1 -> row.addView(buildOptionalKeypadKey(sideTopKey, weight = 1f))
                2 -> row.addView(buildOptionalKeypadKey(sideMidKey, weight = 1f))
            }
            keysContainer.addView(row)
        }

        val bottomRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = keypadRowLayoutParams()
        }
        bottomRow.addView(buildOptionalKeypadKey(bottomLeftKey, weight = 1f))
        bottomRow.addView(buildTextKey(label = "0", weight = 1f, isSpecial = false, textSizeSp = 22f) {
            onKeyText("0")
        })
        bottomRow.addView(
            if (bottomRightKey == " ") {
                buildTextKey(label = "␣", weight = 1f, isSpecial = true, textSizeSp = 18f) {
                    onSpaceClick()
                }.apply {
                    contentDescription = context.getString(R.string.kb_cd_space)
                }
            } else {
                buildOptionalKeypadKey("", weight = 1f)
            }
        )
        bottomRow.addView(buildEnterActionKey(weight = 1f))
        keysContainer.addView(bottomRow)
    }

    private fun renderPhoneKeypad() {
        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9")
        )
        rows.forEachIndexed { idx, digits ->
            val row = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = keypadRowLayoutParams()
            }
            digits.forEach { d ->
                row.addView(buildTextKey(label = d, weight = 1f, isSpecial = false, textSizeSp = 22f) {
                    onKeyText(d)
                })
            }
            when (idx) {
                0 -> row.addView(buildBackspaceKey(weight = 1f))
                1 -> row.addView(buildOptionalKeypadKey("+", weight = 1f))
                2 -> row.addView(buildOptionalKeypadKey("-", weight = 1f))
            }
            keysContainer.addView(row)
        }

        val bottomRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = keypadRowLayoutParams()
        }
        bottomRow.addView(buildTextKey(label = "*", weight = 1f, isSpecial = true, textSizeSp = 22f) {
            onKeyText("*")
        })
        bottomRow.addView(buildTextKey(label = "0", weight = 1f, isSpecial = false, textSizeSp = 22f) {
            onKeyText("0")
        })
        bottomRow.addView(buildTextKey(label = "#", weight = 1f, isSpecial = true, textSizeSp = 20f) {
            onKeyText("#")
        })
        bottomRow.addView(buildEnterActionKey(weight = 1f))
        keysContainer.addView(bottomRow)
    }

    private fun buildOptionalKeypadKey(label: String, weight: Float): View {
        if (label.isEmpty()) {
            return View(context).apply { layoutParams = keyLayoutParams(weight) }
        }
        return buildTextKey(label = label, weight = weight, isSpecial = true, textSizeSp = 20f) {
            onKeyText(label)
        }
    }

    private fun keypadRowLayoutParams(): LayoutParams {
        val rowHeight = dp((keyboardHeight.keyRowDp + 6).coerceAtLeast(50))
        return LayoutParams(LayoutParams.MATCH_PARENT, rowHeight).apply {
            topMargin = dp(4)
            bottomMargin = dp(2)
        }
    }

    private fun buildEnterActionKey(weight: Float = 1.5f): View {
        val labelRes = when (currentEditorAction) {
            EditorAction.GO -> R.string.kb_action_go
            EditorAction.SEARCH -> R.string.kb_action_search
            EditorAction.SEND -> R.string.kb_action_send
            EditorAction.NEXT -> R.string.kb_action_next
            EditorAction.DONE -> R.string.kb_action_done
            EditorAction.NEWLINE,
            EditorAction.CUSTOM,
            EditorAction.NONE -> null
        }
        return if (labelRes != null) {
            val actionText = context.getString(labelRes)
            TextView(context).apply {
                text = actionText
                gravity = Gravity.CENTER
                contentDescription = actionText
                setTextColor(ContextCompat.getColor(context, R.color.kb_on_accent))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                background = ContextCompat.getDrawable(context, R.drawable.keyboard_key_mic_bg)
                isClickable = true
                isFocusable = true
                maxLines = 1
                layoutParams = keyLayoutParams(weight)
                setOnClickListener {
                    onKeyFeedback()
                    onEnter()
                }
            }
        } else {
            buildIconKey(
                iconRes = R.drawable.ic_enter,
                contentDesc = context.getString(R.string.kb_cd_enter),
                weight = weight,
                isAccent = true
            ) {
                onEnter()
            }
        }
    }

    private fun buildCharacterRow(keys: List<String>, sidePaddingDp: Int): LinearLayout {
        val row = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = rowLayoutParams()
            if (sidePaddingDp > 0) {
                val px = dp(sidePaddingDp)
                setPadding(px, 0, px, 0)
            }
        }
        keys.forEach { key ->
            val keyView = buildTextKey(
                label = state.resolveKeyText(key),
                weight = 1f,
                isSpecial = false
            ) {
                handleCharacterKey(key)
            }
            if (state.mode == KeyboardMode.ALPHA) {
                keyView.tag = key
                letterButtons.add(keyView)
            }
            row.addView(keyView)
        }
        return row
    }

    private fun handleCharacterKey(baseKey: String) {
        val text = state.resolveKeyText(baseKey)
        onKeyText(text)
        val updated = state.onCharacterCommitted()
        if (updated != state) {
            state = updated
            updateShiftVisuals()
        }
    }

    private fun updateShiftVisuals() {
        letterButtons.forEach { button ->
            val baseKey = button.tag as? String ?: return@forEach
            button.text = state.resolveKeyText(baseKey)
        }
        val shift = shiftButton ?: return
        when (state.shiftState) {
            ShiftState.OFF -> {
                shift.background = ContextCompat.getDrawable(context, R.drawable.keyboard_key_special_bg)
                shift.imageTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(context, R.color.kb_key_text)
                )
            }
            ShiftState.ON -> {
                shift.background = ContextCompat.getDrawable(context, R.drawable.keyboard_key_special_bg)
                shift.imageTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(context, R.color.kb_accent)
                )
            }
            ShiftState.LOCKED -> {
                shift.background = ContextCompat.getDrawable(context, R.drawable.keyboard_key_mic_bg)
                shift.imageTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(context, R.color.kb_on_accent)
                )
            }
        }
    }

    private fun renderEmojiPicker() {
        // Category tab strip
        val tabsScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(36))
        }
        val tabsRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), 0, dp(4), 0)
        }
        EmojiCategory.entries.forEach { category ->
            val selected = category == selectedEmojiCategory
            val tab = TextView(context).apply {
                text = category.label
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                typeface = Typeface.create(
                    Typeface.DEFAULT,
                    if (selected) Typeface.BOLD else Typeface.NORMAL
                )
                setTextColor(
                    ContextCompat.getColor(
                        context,
                        if (selected) R.color.kb_on_accent else R.color.kb_status_text
                    )
                )
                background = ContextCompat.getDrawable(
                    context,
                    if (selected) R.drawable.keyboard_key_mic_bg else R.drawable.keyboard_key_special_bg
                )
                setPadding(dp(10), dp(4), dp(10), dp(4))
                isClickable = true
                isFocusable = true
                layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, dp(28)).apply {
                    marginEnd = dp(4)
                }
                setOnClickListener {
                    onKeyFeedback()
                    selectedEmojiCategory = category
                    renderKeys()
                }
            }
            tabsRow.addView(tab)
        }
        tabsScroll.addView(tabsRow)
        keysContainer.addView(tabsScroll)

        // Scrollable 7-column emoji grid sized to match normal keyboard height (~144dp).
        val gridScroll = ScrollView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(138)).apply {
                topMargin = dp(4)
            }
        }
        val grid = LinearLayout(context).apply {
            orientation = VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }
        val emojis = EmojiCatalog.emojisFor(selectedEmojiCategory, recentEmojisProvider())
        if (emojis.isEmpty()) {
            val empty = TextView(context).apply {
                text = context.getString(R.string.kb_emoji_empty_recent)
                gravity = Gravity.CENTER
                setTextColor(ContextCompat.getColor(context, R.color.kb_status_text))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(120))
            }
            grid.addView(empty)
        } else {
            emojis.chunked(EMOJI_COLUMNS).forEach { chunk ->
                val row = LinearLayout(context).apply {
                    orientation = HORIZONTAL
                    layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(44))
                }
                chunk.forEach { emoji ->
                    val cell = TextView(context).apply {
                        text = emoji
                        gravity = Gravity.CENTER
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
                        isClickable = true
                        isFocusable = true
                        layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, 1f)
                        setOnClickListener {
                            onKeyFeedback()
                            onEmojiClick(emoji)
                        }
                    }
                    row.addView(cell)
                }
                repeat(EMOJI_COLUMNS - chunk.size) {
                    row.addView(View(context).apply {
                        layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, 1f)
                    })
                }
                grid.addView(row)
            }
        }
        gridScroll.addView(grid)
        keysContainer.addView(gridScroll)

        // Bottom bar: ABC + Space + Backspace
        val bottomRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = rowLayoutParams()
        }
        bottomRow.addView(
            buildTextKey(
                label = context.getString(R.string.kb_key_alpha),
                weight = 1.5f,
                isSpecial = true,
                textSizeSp = 13f
            ) {
                isEmojiPickerOpen = false
                renderKeys()
            }.apply {
                contentDescription = context.getString(R.string.kb_cd_alpha)
            }
        )
        bottomRow.addView(
            buildTextKey(
                label = context.getString(R.string.kb_key_space),
                weight = 4f,
                isSpecial = false,
                textSizeSp = 12f
            ) {
                onSpaceClick()
            }.apply {
                contentDescription = context.getString(R.string.kb_cd_space)
                setTextColor(ContextCompat.getColor(context, R.color.kb_status_text))
            }
        )
        bottomRow.addView(buildBackspaceKey(weight = 1.5f))
        keysContainer.addView(bottomRow)
    }

    private fun buildTextKey(
        label: String,
        weight: Float,
        isSpecial: Boolean,
        textSizeSp: Float = 18f,
        onClick: () -> Unit
    ): TextView {
        return TextView(context).apply {
            text = label
            gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(context, R.color.kb_key_text))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, textSizeSp)
            background = ContextCompat.getDrawable(
                context,
                if (isSpecial) R.drawable.keyboard_key_special_bg else R.drawable.keyboard_key_bg
            )
            isClickable = true
            isFocusable = true
            layoutParams = keyLayoutParams(weight)
            setOnClickListener {
                onKeyFeedback()
                onClick()
            }
        }
    }

    private fun buildIconKey(
        @DrawableRes iconRes: Int,
        contentDesc: String,
        weight: Float,
        isAccent: Boolean = false,
        onClick: () -> Unit
    ): ImageView {
        return ImageView(context).apply {
            setImageResource(iconRes)
            scaleType = ImageView.ScaleType.CENTER
            contentDescription = contentDesc
            background = ContextCompat.getDrawable(
                context,
                if (isAccent) R.drawable.keyboard_key_mic_bg else R.drawable.keyboard_key_special_bg
            )
            imageTintList = ColorStateList.valueOf(
                ContextCompat.getColor(
                    context,
                    if (isAccent) R.color.kb_on_accent else R.color.kb_key_text
                )
            )
            isClickable = true
            isFocusable = true
            layoutParams = keyLayoutParams(weight)
            setOnClickListener {
                onKeyFeedback()
                onClick()
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildBackspaceKey(weight: Float): ImageView {
        return ImageView(context).apply {
            setImageResource(R.drawable.ic_backspace)
            scaleType = ImageView.ScaleType.CENTER
            contentDescription = context.getString(R.string.kb_cd_backspace)
            background = ContextCompat.getDrawable(context, R.drawable.keyboard_key_special_bg)
            imageTintList = ColorStateList.valueOf(
                ContextCompat.getColor(context, R.color.kb_key_text)
            )
            isClickable = true
            isFocusable = true
            layoutParams = keyLayoutParams(weight)
            setOnTouchListener { view, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        view.isPressed = true
                        onKeyFeedback()
                        onBackspace()
                        isBackspaceHeld = true
                        mainHandler.removeCallbacks(backspaceRepeatRunnable)
                        mainHandler.postDelayed(backspaceRepeatRunnable, BACKSPACE_REPEAT_DELAY_MS)
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        view.isPressed = false
                        stopBackspaceRepeat()
                        true
                    }
                    else -> false
                }
            }
        }
    }

    private fun stopBackspaceRepeat() {
        isBackspaceHeld = false
        mainHandler.removeCallbacks(backspaceRepeatRunnable)
    }

    private fun rowLayoutParams(): LayoutParams {
        return LayoutParams(LayoutParams.MATCH_PARENT, dp(keyboardHeight.keyRowDp)).apply {
            topMargin = dp(4)
            bottomMargin = dp(2)
        }
    }

    private fun keyLayoutParams(weight: Float): LayoutParams {
        return LayoutParams(0, LayoutParams.MATCH_PARENT, weight).apply {
            marginStart = dp(2)
            marginEnd = dp(2)
        }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    private fun fallbackNavBarHeightPx(): Int {
        val resId = resources.getIdentifier("navigation_bar_height", "dimen", "android")
        return if (resId > 0) resources.getDimensionPixelSize(resId) else dp(24)
    }

    companion object {
        private const val BACKSPACE_REPEAT_DELAY_MS = 450L
        private const val BACKSPACE_REPEAT_INTERVAL_MS = 65L
        private const val EMOJI_COLUMNS = 7
    }
}
