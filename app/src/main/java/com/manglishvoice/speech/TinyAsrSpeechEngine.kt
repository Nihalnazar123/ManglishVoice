package com.manglishvoice.speech

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * On-device Malayalam [SpeechEngine] backed by TinyASR (`libtinyasr_jni.so`) and [AudioRecord].
 *
 * Audio stays 100% on-device and is never persisted or logged. Raw model packs (`*.tzf` +
 * `silero_vad.onnx`) are supplied via [modelFile] and [vadFile]; when either is missing this
 * engine reports [OfflineAvailability.LanguagePackMissing] and never silently falls back online.
 */
class TinyAsrSpeechEngine(
    private val context: Context,
    private val modelFile: File,
    private val vadFile: File,
    private val listener: SpeechEngineListener,
    private val threads: Int = DEFAULT_THREADS,
    private val onAudioLevel: (Float) -> Unit = {}
) : SpeechEngine {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val sessionGuard = SpeechSessionGuard()
    private val recordingFlag = AtomicBoolean(false)
    private val executor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "TinyAsrWorker").apply { isDaemon = true }
    }

    @Volatile
    private var modelHandle: Long = 0L

    override fun isAvailable(): Boolean = TinyAsrNative.isLoaded

    override fun isOnDeviceAvailable(): Boolean =
        TinyAsrNative.isLoaded && modelFile.isFile && vadFile.isFile

    override fun checkOfflineSupport(locale: String, onResult: (OfflineAvailability) -> Unit) {
        val availability = when {
            !TinyAsrNative.isLoaded -> OfflineAvailability.UnsupportedDevice
            !modelFile.isFile || !vadFile.isFile -> OfflineAvailability.ModelNotInstalled
            else -> OfflineAvailability.Available("tinyasr-ml")
        }
        onResult(availability)
    }

    override fun start(editorSessionId: Long, locale: String) {
        if (!hasRecordAudioPermission()) {
            val gen = sessionGuard.begin(editorSessionId)
            emitTerminal(gen, SpeechEngineState.Error(editorSessionId, SpeechError.PermissionDenied))
            return
        }
        if (!isOnDeviceAvailable()) {
            val gen = sessionGuard.begin(editorSessionId)
            val err = if (!TinyAsrNative.isLoaded) {
                SpeechError.RecognizerUnavailable
            } else {
                SpeechError.LanguageUnsupported
            }
            emitTerminal(gen, SpeechEngineState.Error(editorSessionId, err))
            return
        }

        // Cancel any previous in-flight session cleanly.
        recordingFlag.set(false)
        val generation = sessionGuard.begin(editorSessionId)
        recordingFlag.set(true)
        emitState(SpeechEngineState.Listening(editorSessionId))

        val lang = PcmConverter.normalizeLanguageCode(locale)
        executor.execute {
            runRecognitionSession(generation, editorSessionId, lang)
        }
    }

    override fun stop() {
        val editorSessionId = sessionGuard.activeEditorSessionId() ?: return
        if (recordingFlag.compareAndSet(true, false)) {
            emitState(SpeechEngineState.Processing(editorSessionId))
        }
    }

    override fun cancel() {
        recordingFlag.set(false)
        sessionGuard.cancel()
        emitState(SpeechEngineState.Idle)
    }

    override fun release() {
        recordingFlag.set(false)
        sessionGuard.cancel()
        executor.execute {
            val handle = modelHandle
            modelHandle = 0L
            if (handle != 0L && TinyAsrNative.isLoaded) {
                TinyAsrNative.freeModels(handle)
            }
        }
        executor.shutdown()
    }

    private fun runRecognitionSession(generation: Long, editorSessionId: Long, lang: String) {
        var audioRecord: AudioRecord? = null
        var sessionHandle = 0L
        val committedWords = mutableListOf<String>()

        try {
            val loadedModel = ensureModelLoaded()
            if (loadedModel == 0L) {
                emitTerminal(
                    generation,
                    SpeechEngineState.Error(editorSessionId, SpeechError.RecognizerUnavailable)
                )
                return
            }

            val err = arrayOfNulls<String>(1)
            sessionHandle = TinyAsrNative.sessionNew(
                modelHandle = loadedModel,
                lang = lang,
                beam = DEFAULT_BEAM,
                lowCpu = 0,
                errorOut = err
            )
            if (sessionHandle == 0L) {
                emitTerminal(
                    generation,
                    SpeechEngineState.Error(editorSessionId, SpeechError.LanguageUnsupported)
                )
                return
            }

            val minBuf = AudioRecord.getMinBufferSize(
                PcmConverter.TARGET_SAMPLE_RATE_HZ,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) {
                emitTerminal(
                    generation,
                    SpeechEngineState.Error(editorSessionId, SpeechError.AudioError)
                )
                return
            }

            val bufferBytes = maxOf(minBuf, PcmConverter.CHUNK_SAMPLES * 2 * 2)
            audioRecord = createAudioRecord(bufferBytes)
            if (audioRecord == null || audioRecord.state != AudioRecord.STATE_INITIALIZED) {
                emitTerminal(
                    generation,
                    SpeechEngineState.Error(editorSessionId, SpeechError.AudioBusy)
                )
                return
            }

            val pcm16 = ShortArray(PcmConverter.CHUNK_SAMPLES)
            val pcmFloat = FloatArray(PcmConverter.CHUNK_SAMPLES)
            audioRecord.startRecording()

            while (recordingFlag.get() && sessionGuard.acceptPartial(generation)) {
                val read = audioRecord.read(pcm16, 0, pcm16.size)
                if (read < 0) {
                    emitTerminal(
                        generation,
                        SpeechEngineState.Error(editorSessionId, SpeechError.AudioError)
                    )
                    return
                }
                if (read == 0) continue

                val level = AudioLevelNormalizer.fromPcm16(pcm16, read)
                mainHandler.post {
                    if (sessionGuard.acceptPartial(generation)) {
                        onAudioLevel(level)
                    }
                }

                val count = PcmConverter.pcm16ToFloat(pcm16, read, pcmFloat)
                val json = TinyAsrNative.sessionPush(sessionHandle, pcmFloat, count)
                val events = TinyAsrJsonParser.parseEvents(json)
                applyEvents(events, committedWords)

                if (sessionGuard.acceptPartial(generation)) {
                    val preview = TinyAsrJsonParser.joinWords(committedWords + events.partialWords)
                    if (preview.isNotBlank()) {
                        emitState(SpeechEngineState.PartialResult(editorSessionId, preview))
                    }
                }
            }

            // If cancelled during capture, discard without calling finish.
            if (!sessionGuard.acceptPartial(generation)) {
                return
            }

            val finishJson = TinyAsrNative.sessionFinish(sessionHandle)
            val finishEvents = TinyAsrJsonParser.parseEvents(finishJson)
            applyEvents(finishEvents, committedWords)

            val finalText = TinyAsrJsonParser.joinWords(committedWords).trim()
            if (finalText.isEmpty()) {
                emitTerminal(
                    generation,
                    SpeechEngineState.Error(editorSessionId, SpeechError.NoSpeech)
                )
            } else {
                emitTerminal(
                    generation,
                    SpeechEngineState.FinalResult(editorSessionId, finalText)
                )
            }
        } catch (_: SecurityException) {
            emitTerminal(
                generation,
                SpeechEngineState.Error(editorSessionId, SpeechError.PermissionDenied)
            )
        } catch (_: Throwable) {
            emitTerminal(
                generation,
                SpeechEngineState.Error(editorSessionId, SpeechError.ClientError)
            )
        } finally {
            recordingFlag.set(false)
            try {
                audioRecord?.stop()
            } catch (_: IllegalStateException) {
                // Recorder may not have started cleanly.
            }
            try {
                audioRecord?.release()
            } catch (_: Throwable) {
                // Best-effort release.
            }
            if (sessionHandle != 0L && TinyAsrNative.isLoaded) {
                TinyAsrNative.sessionFree(sessionHandle)
            }
        }
    }

    private fun ensureModelLoaded(): Long {
        val current = modelHandle
        if (current != 0L) return current
        val err = arrayOfNulls<String>(1)
        val loaded = TinyAsrNative.loadModelFiles(
            asrPath = modelFile.absolutePath,
            vadPath = vadFile.absolutePath,
            errorOut = err
        )
        if (loaded != 0L) {
            TinyAsrNative.setThreads(loaded, threads.coerceIn(1, 8))
            modelHandle = loaded
        }
        return loaded
    }

    private fun applyEvents(events: TinyAsrEvents, committedWords: MutableList<String>) {
        val replaced = events.replacedWords
        if (replaced != null) {
            committedWords.clear()
            committedWords.addAll(replaced)
        } else if (events.committedWords.isNotEmpty()) {
            committedWords.addAll(events.committedWords)
        }
    }

    @Suppress("MissingPermission")
    private fun createAudioRecord(bufferBytes: Int): AudioRecord? {
        return try {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                PcmConverter.TARGET_SAMPLE_RATE_HZ,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferBytes
            )
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private fun hasRecordAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun emitTerminal(generation: Long, state: SpeechEngineState) {
        if (sessionGuard.acceptTerminal(generation)) {
            emitState(state)
        }
    }

    private fun emitState(state: SpeechEngineState) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            listener.onStateChanged(state)
        } else {
            mainHandler.post { listener.onStateChanged(state) }
        }
    }

    companion object {
        const val DEFAULT_THREADS = 2
        const val DEFAULT_BEAM = 0 // TinyASR default (4)
        const val MODEL_FILE_NAME = "ta-te-kn-ml.tzf"
        const val VAD_FILE_NAME = "silero_vad.onnx"
    }
}
