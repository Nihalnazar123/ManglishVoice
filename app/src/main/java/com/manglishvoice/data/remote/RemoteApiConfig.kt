package com.manglishvoice.data.remote

/**
 * Validated configuration for the optional Manglish Voice backend API.
 *
 * Security guarantees:
 * - No API keys or provider secrets are stored in the Android app.
 * - Rejects non-HTTPS production base URLs.
 */
data class RemoteApiConfig(
    val baseUrl: String,
    val connectTimeoutMs: Int = DEFAULT_CONNECT_TIMEOUT_MS,
    val readTimeoutMs: Int = DEFAULT_READ_TIMEOUT_MS
) {
    val isHttps: Boolean
        get() = baseUrl.startsWith("https://", ignoreCase = true)

    fun isValid(): Boolean {
        return isHttps &&
            baseUrl.length > "https://".length &&
            connectTimeoutMs in MIN_TIMEOUT_MS..MAX_TIMEOUT_MS &&
            readTimeoutMs in MIN_TIMEOUT_MS..MAX_TIMEOUT_MS
    }

    fun convertEndpointUrl(): String {
        val normalized = baseUrl.trimEnd('/')
        return "$normalized$CONVERT_PATH"
    }

    companion object {
        const val CONVERT_PATH = "/v1/manglish/convert"
        const val DEFAULT_CONNECT_TIMEOUT_MS = 3_000
        const val DEFAULT_READ_TIMEOUT_MS = 5_000
        private const val MIN_TIMEOUT_MS = 500
        private const val MAX_TIMEOUT_MS = 30_000
    }
}

/**
 * Result returned by an optional remote conversion call.
 */
sealed class RemoteConvertResult {
    data class Success(
        val rawManglish: String,
        val manglish: String,
        val corrected: Boolean
    ) : RemoteConvertResult()

    data object DisabledOrUnconfigured : RemoteConvertResult()
    data object Unauthorized : RemoteConvertResult()
    data object RateLimited : RemoteConvertResult()
    data object Timeout : RemoteConvertResult()
    data object NetworkError : RemoteConvertResult()
    data class InvalidResponse(val reason: String) : RemoteConvertResult()
}

/**
 * Contract for optional remote Manglish conversion (used only when online backend is enabled).
 */
interface RemoteManglishClient {
    fun convert(text: String, correct: Boolean): RemoteConvertResult
}
