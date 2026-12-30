package com.manglishvoice.speech

/**
 * Listener receiving structured state updates from a [SpeechEngine].
 */
fun interface SpeechEngineListener {
    fun onStateChanged(state: SpeechEngineState)
}

/**
 * Provider-neutral abstraction for Malayalam speech recognition.
 *
 * Implementations recognize speech into Malayalam-script text as an intermediate result.
 * Transliteration and optional correction are separate downstream stages.
 */
interface SpeechEngine {
    fun isAvailable(): Boolean
    fun isOnDeviceAvailable(): Boolean
    fun checkOfflineSupport(
        locale: String = DEFAULT_LOCALE,
        onResult: (OfflineAvailability) -> Unit
    ) {
        onResult(OfflineAvailability.UnsupportedDevice)
    }
    fun requestOfflineModelDownload(locale: String = DEFAULT_LOCALE): Boolean = false
    fun start(editorSessionId: Long, locale: String = DEFAULT_LOCALE)
    fun stop()
    fun cancel()
    fun release()

    companion object {
        const val DEFAULT_LOCALE = "ml-IN"
    }
}
