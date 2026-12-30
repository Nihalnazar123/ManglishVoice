package com.manglishvoice.speech

/**
 * Provider-neutral errors produced by a [SpeechEngine].
 */
sealed class SpeechError {
    data object PermissionDenied : SpeechError()
    data object RecognizerUnavailable : SpeechError()
    data object AudioBusy : SpeechError()
    data object NoSpeech : SpeechError()
    data object NetworkError : SpeechError()
    data object Timeout : SpeechError()
    data object LanguageUnsupported : SpeechError()
    data object AudioError : SpeechError()
    data object ClientError : SpeechError()
    data object ServerError : SpeechError()
    data class Unknown(val code: Int) : SpeechError()
}

/**
 * Explicit lifecycle states emitted by a [SpeechEngine].
 *
 * Every active state carries the originating [sessionId] from
 * [com.manglishvoice.keyboard.EditorSessionManager] so stale results cannot leak across fields.
 */
sealed class SpeechEngineState {
    data object Idle : SpeechEngineState()
    data class Listening(val sessionId: Long) : SpeechEngineState()
    data class Processing(val sessionId: Long) : SpeechEngineState()
    data class PartialResult(val sessionId: Long, val text: String) : SpeechEngineState()
    data class FinalResult(val sessionId: Long, val text: String) : SpeechEngineState()
    data class Error(val sessionId: Long, val error: SpeechError) : SpeechEngineState()
}

/**
 * Pure Kotlin mapper for Android [android.speech.SpeechRecognizer] error constants so mapping
 * logic is unit-testable directly on the JVM.
 */
object SpeechErrorMapper {
    // android.speech.SpeechRecognizer.ERROR_* constants
    const val ERROR_NETWORK_TIMEOUT = 1
    const val ERROR_NETWORK = 2
    const val ERROR_AUDIO = 3
    const val ERROR_SERVER = 4
    const val ERROR_CLIENT = 5
    const val ERROR_SPEECH_TIMEOUT = 6
    const val ERROR_NO_MATCH = 7
    const val ERROR_RECOGNIZER_BUSY = 8
    const val ERROR_INSUFFICIENT_PERMISSIONS = 9
    const val ERROR_TOO_MANY_REQUESTS = 10
    const val ERROR_SERVER_DISCONNECTED = 11
    const val ERROR_LANGUAGE_NOT_SUPPORTED = 12
    const val ERROR_LANGUAGE_UNAVAILABLE = 13

    fun fromAndroidCode(errorCode: Int): SpeechError = when (errorCode) {
        ERROR_NETWORK_TIMEOUT -> SpeechError.Timeout
        ERROR_NETWORK, ERROR_SERVER_DISCONNECTED -> SpeechError.NetworkError
        ERROR_AUDIO -> SpeechError.AudioError
        ERROR_SERVER, ERROR_TOO_MANY_REQUESTS -> SpeechError.ServerError
        ERROR_CLIENT -> SpeechError.ClientError
        ERROR_SPEECH_TIMEOUT, ERROR_NO_MATCH -> SpeechError.NoSpeech
        ERROR_RECOGNIZER_BUSY -> SpeechError.AudioBusy
        ERROR_INSUFFICIENT_PERMISSIONS -> SpeechError.PermissionDenied
        ERROR_LANGUAGE_NOT_SUPPORTED, ERROR_LANGUAGE_UNAVAILABLE -> SpeechError.LanguageUnsupported
        else -> SpeechError.Unknown(errorCode)
    }
}
