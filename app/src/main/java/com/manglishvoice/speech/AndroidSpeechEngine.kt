package com.manglishvoice.speech

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat

/**
 * [SpeechEngine] adapter backed by Android's [SpeechRecognizer].
 *
 * Privacy and reliability guarantees:
 * - Never logs recognized text or raw audio.
 * - Guards every callback with [SpeechSessionGuard] to drop stale or duplicate results.
 * - Releases the recognizer cleanly on [release].
 * - Checks device/on-device availability honestly at runtime.
 */
class AndroidSpeechEngine(
    context: Context,
    private val listener: SpeechEngineListener,
    private val onAudioLevel: (Float) -> Unit = {}
) : SpeechEngine {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val sessionGuard = SpeechSessionGuard()
    private var recognizer: SpeechRecognizer? = null

    override fun isAvailable(): Boolean {
        return runCatching { SpeechRecognizer.isRecognitionAvailable(appContext) }
            .getOrDefault(false)
    }

    override fun isOnDeviceAvailable(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext) }
                .getOrDefault(false)
        } else {
            false
        }
    }

    override fun checkOfflineSupport(
        locale: String,
        onResult: (OfflineAvailability) -> Unit
    ) {
        runOnMain {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || !isOnDeviceAvailable()) {
                onResult(OfflineAvailability.UnsupportedDevice)
                return@runOnMain
            }

            val onDeviceRecognizer = runCatching {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
            }.getOrNull() ?: run {
                onResult(OfflineAvailability.UnsupportedDevice)
                return@runOnMain
            }

            val intent = buildRecognitionIntent(locale)
            runCatching {
                onDeviceRecognizer.checkRecognitionSupport(
                    intent,
                    ContextCompat.getMainExecutor(appContext),
                    object : RecognitionSupportCallback {
                        override fun onSupportResult(support: RecognitionSupport) {
                            val availability = when {
                                support.installedOnDeviceLanguages.any { it.equals(locale, ignoreCase = true) } ->
                                    OfflineAvailability.Available("android-on-device-$locale")
                                support.supportedOnDeviceLanguages.any { it.equals(locale, ignoreCase = true) } ->
                                    OfflineAvailability.LanguagePackMissing
                                support.pendingOnDeviceLanguages.any { it.equals(locale, ignoreCase = true) } ->
                                    OfflineAvailability.LanguagePackMissing
                                else -> OfflineAvailability.UnsupportedDevice
                            }
                            runCatching { onDeviceRecognizer.destroy() }
                            onResult(availability)
                        }

                        override fun onError(error: Int) {
                            runCatching { onDeviceRecognizer.destroy() }
                            onResult(OfflineAvailability.LanguagePackMissing)
                        }
                    }
                )
            }.onFailure {
                runCatching { onDeviceRecognizer.destroy() }
                onResult(OfflineAvailability.UnsupportedDevice)
            }
        }
    }

    override fun requestOfflineModelDownload(locale: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || !isOnDeviceAvailable()) {
            return false
        }
        val onDeviceRecognizer = runCatching {
            SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
        }.getOrNull() ?: return false

        return runCatching {
            onDeviceRecognizer.triggerModelDownload(buildRecognitionIntent(locale, allowCodeSwitch = false))
            true
        }.getOrDefault(false).also {
            mainHandler.postDelayed({ runCatching { onDeviceRecognizer.destroy() } }, 1_000L)
        }
    }

    override fun start(editorSessionId: Long, locale: String) {
        runOnMain {
            if (!isAvailable()) {
                listener.onStateChanged(
                    SpeechEngineState.Error(editorSessionId, SpeechError.RecognizerUnavailable)
                )
                return@runOnMain
            }

            // Cancel any in-flight utterance before starting a fresh session.
            cancelInternal()

            val generation = sessionGuard.begin(editorSessionId)
            val engine = ensureRecognizer(generation, editorSessionId) ?: run {
                sessionGuard.cancel()
                listener.onStateChanged(
                    SpeechEngineState.Error(editorSessionId, SpeechError.RecognizerUnavailable)
                )
                return@runOnMain
            }

            val intent = buildRecognitionIntent(locale)

            listener.onStateChanged(SpeechEngineState.Listening(editorSessionId))
            runCatching {
                engine.startListening(intent)
            }.onFailure {
                if (sessionGuard.acceptTerminal(generation)) {
                    listener.onStateChanged(
                        SpeechEngineState.Error(editorSessionId, SpeechError.RecognizerUnavailable)
                    )
                }
            }
        }
    }

    override fun stop() {
        runOnMain {
            val sessionId = sessionGuard.activeEditorSessionId() ?: return@runOnMain
            listener.onStateChanged(SpeechEngineState.Processing(sessionId))
            runCatching { recognizer?.stopListening() }
        }
    }

    override fun cancel() {
        runOnMain {
            cancelInternal()
            listener.onStateChanged(SpeechEngineState.Idle)
        }
    }

    override fun release() {
        runOnMain {
            sessionGuard.cancel()
            runCatching { recognizer?.cancel() }
            runCatching { recognizer?.destroy() }
            recognizer = null
        }
    }

    private fun cancelInternal() {
        sessionGuard.cancel()
        runCatching { recognizer?.cancel() }
    }

    private fun ensureRecognizer(generation: Long, editorSessionId: Long): SpeechRecognizer? {
        // Recreate cleanly per session to ensure listener always captures current generation.
        runCatching { recognizer?.destroy() }
        val instance = runCatching {
            SpeechRecognizer.createSpeechRecognizer(appContext)
        }.getOrNull() ?: return null

        instance.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) {
                if (sessionGuard.acceptPartial(generation)) {
                    onAudioLevel(AudioLevelNormalizer.fromRmsDb(rmsdB))
                }
            }
            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                if (sessionGuard.acceptPartial(generation)) {
                    listener.onStateChanged(SpeechEngineState.Processing(editorSessionId))
                }
            }

            override fun onError(error: Int) {
                if (!sessionGuard.acceptTerminal(generation)) return
                listener.onStateChanged(
                    SpeechEngineState.Error(editorSessionId, SpeechErrorMapper.fromAndroidCode(error))
                )
            }

            override fun onResults(results: Bundle?) {
                if (!sessionGuard.acceptTerminal(generation)) return
                val text = extractTopHypothesis(results)
                if (text.isBlank()) {
                    listener.onStateChanged(
                        SpeechEngineState.Error(editorSessionId, SpeechError.NoSpeech)
                    )
                } else {
                    listener.onStateChanged(SpeechEngineState.FinalResult(editorSessionId, text))
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (!sessionGuard.acceptPartial(generation)) return
                val text = extractTopHypothesis(partialResults)
                if (text.isNotBlank()) {
                    listener.onStateChanged(SpeechEngineState.PartialResult(editorSessionId, text))
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        recognizer = instance
        return instance
    }

    private fun buildRecognitionIntent(locale: String, allowCodeSwitch: Boolean = true): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, locale)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
            if (allowCodeSwitch &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                locale.startsWith("ml", ignoreCase = true)
            ) {
                putExtra(
                    RecognizerIntent.EXTRA_ENABLE_LANGUAGE_SWITCH,
                    RecognizerIntent.LANGUAGE_SWITCH_QUICK_RESPONSE
                )
                putStringArrayListExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_SWITCH_ALLOWED_LANGUAGES,
                    arrayListOf(locale, "en-IN")
                )
            }
        }
    }

    private fun extractTopHypothesis(bundle: Bundle?): String {
        val matches = bundle?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        return matches?.firstOrNull()?.trim().orEmpty()
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }
}
