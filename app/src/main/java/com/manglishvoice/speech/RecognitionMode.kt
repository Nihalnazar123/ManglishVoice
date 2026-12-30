package com.manglishvoice.speech

/**
 * User-selectable speech recognition execution mode.
 */
enum class RecognitionMode {
    AUTO,
    ONLINE,
    OFFLINE
}

/**
 * Verified runtime status of offline Malayalam (`ml-IN`) speech recognition on the device.
 */
sealed class OfflineAvailability {
    data class Available(val providerName: String) : OfflineAvailability()
    data object LanguagePackMissing : OfflineAvailability()
    data object ModelNotInstalled : OfflineAvailability()
    data object UnsupportedDevice : OfflineAvailability()
}

/**
 * Explicit routing outcome produced by [SpeechModeRouter].
 */
sealed class RouteDecision {
    data object UseOnline : RouteDecision()
    data class UseOffline(val providerName: String) : RouteDecision()
    data class Blocked(val error: SpeechError) : RouteDecision()
}

/**
 * Privacy-respecting router selecting online vs offline speech recognition.
 *
 * Non-negotiable guarantee:
 * - When [RecognitionMode.OFFLINE] is selected, this router **never** silently falls back to
 *   online recognition.
 */
class SpeechModeRouter {
    fun resolve(
        mode: RecognitionMode,
        isOnlineAvailable: Boolean,
        offlineAvailability: OfflineAvailability
    ): RouteDecision {
        return when (mode) {
            RecognitionMode.ONLINE -> {
                if (isOnlineAvailable) RouteDecision.UseOnline
                else RouteDecision.Blocked(SpeechError.RecognizerUnavailable)
            }
            RecognitionMode.OFFLINE -> {
                when (offlineAvailability) {
                    is OfflineAvailability.Available ->
                        RouteDecision.UseOffline(offlineAvailability.providerName)
                    OfflineAvailability.LanguagePackMissing,
                    OfflineAvailability.ModelNotInstalled ->
                        RouteDecision.Blocked(SpeechError.LanguageUnsupported)
                    OfflineAvailability.UnsupportedDevice ->
                        RouteDecision.Blocked(SpeechError.RecognizerUnavailable)
                }
            }
            RecognitionMode.AUTO -> {
                when {
                    offlineAvailability is OfflineAvailability.Available ->
                        RouteDecision.UseOffline(offlineAvailability.providerName)
                    isOnlineAvailable -> RouteDecision.UseOnline
                    offlineAvailability is OfflineAvailability.LanguagePackMissing ||
                        offlineAvailability is OfflineAvailability.ModelNotInstalled ->
                        RouteDecision.Blocked(SpeechError.LanguageUnsupported)
                    else -> RouteDecision.Blocked(SpeechError.RecognizerUnavailable)
                }
            }
        }
    }
}
