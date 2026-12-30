package com.manglishvoice.speech

import android.content.Context
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.zip.GZIPInputStream

/**
 * Metadata for an upstream TinyASR Apache-2.0 downloadable artifact.
 */
data class TinyAsrModelArtifact(
    val url: String,
    val compressedFileName: String,
    val targetFileName: String,
    val expectedCompressedBytes: Long,
    val expectedCompressedSha256: String
)

/**
 * UI-friendly state of the local offline Malayalam model pack.
 */
sealed class OfflineModelState {
    data object NotInstalled : OfflineModelState()
    data class Downloading(val progress: Float, val label: String) : OfflineModelState()
    data class Installed(val sizeMb: Int) : OfflineModelState()
    data class Error(val message: String) : OfflineModelState()
}

/**
 * Manages optional on-device TinyASR model packs inside app-private storage (`filesDir/tinyasr`).
 *
 * Security & privacy guarantees:
 * - Downloads run **only** on explicit user action over HTTPS (no redirects to HTTP).
 * - Every `.gz` archive is verified against a pinned SHA-256 checksum **before** decompression.
 * - Decompression writes to a `.tmp` file and atomically renames on success; partial/corrupt files
 *   are deleted immediately.
 */
class TinyAsrModelManager(
    private val modelsDir: File
) {
    constructor(context: Context) : this(File(context.filesDir, MODELS_DIR_NAME))

    fun modelFile(): File = File(modelsDir, TinyAsrSpeechEngine.MODEL_FILE_NAME)

    fun vadFile(): File = File(modelsDir, TinyAsrSpeechEngine.VAD_FILE_NAME)

    fun isModelInstalled(): Boolean {
        val model = modelFile()
        val vad = vadFile()
        return model.isFile && model.length() > 0L && vad.isFile && vad.length() > 0L
    }

    fun installedSizeBytes(): Long {
        if (!isModelInstalled()) return 0L
        return modelFile().length() + vadFile().length()
    }

    fun currentState(): OfflineModelState {
        return if (isModelInstalled()) {
            val mb = ((installedSizeBytes() + (1024 * 1024 - 1)) / (1024 * 1024)).toInt()
            OfflineModelState.Installed(sizeMb = mb)
        } else {
            OfflineModelState.NotInstalled
        }
    }

    /**
     * Downloads, verifies (SHA-256), and decompresses both required TinyASR artifacts.
     * Must be invoked on a background thread.
     */
    fun downloadAndInstall(
        artifacts: List<TinyAsrModelArtifact> = DEFAULT_ARTIFACTS,
        isCancelled: () -> Boolean = { false },
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ): Result<Unit> {
        return try {
            if (!modelsDir.exists() && !modelsDir.mkdirs()) {
                return Result.failure(IOException("Unable to create model directory"))
            }

            val totalExpected = artifacts.sumOf { it.expectedCompressedBytes }.coerceAtLeast(1L)
            var downloadedBefore = 0L

            for (artifact in artifacts) {
                if (isCancelled()) {
                    return Result.failure(IOException("Download cancelled"))
                }

                val gzTmp = File(modelsDir, "${artifact.compressedFileName}.tmp")
                val outTmp = File(modelsDir, "${artifact.targetFileName}.tmp")
                val target = File(modelsDir, artifact.targetFileName)

                try {
                    onProgress(
                        (downloadedBefore.toFloat() / totalExpected).coerceIn(0f, 1f),
                        "Downloading ${artifact.targetFileName}…"
                    )

                    downloadHttps(
                        urlString = artifact.url,
                        destination = gzTmp,
                        isCancelled = isCancelled,
                        onBytesRead = { bytes ->
                            val ratio = ((downloadedBefore + bytes).toFloat() / totalExpected)
                                .coerceIn(0f, 0.95f)
                            onProgress(ratio, "Downloading ${artifact.targetFileName}…")
                        }
                    )

                    onProgress(
                        ((downloadedBefore + artifact.expectedCompressedBytes).toFloat() / totalExpected)
                            .coerceIn(0f, 0.97f),
                        "Verifying ${artifact.targetFileName}…"
                    )

                    if (!verifySha256(gzTmp, artifact.expectedCompressedSha256)) {
                        return Result.failure(
                            IOException("Checksum verification failed for ${artifact.compressedFileName}")
                        )
                    }

                    onProgress(0.98f, "Extracting ${artifact.targetFileName}…")
                    gunzipToFile(gzTmp, outTmp)

                    if (target.exists() && !target.delete()) {
                        return Result.failure(IOException("Unable to replace ${artifact.targetFileName}"))
                    }
                    if (!outTmp.renameTo(target)) {
                        return Result.failure(IOException("Unable to finalize ${artifact.targetFileName}"))
                    }
                    downloadedBefore += artifact.expectedCompressedBytes
                } finally {
                    gzTmp.delete()
                    if (outTmp.exists()) outTmp.delete()
                }
            }

            onProgress(1f, "Ready")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun deleteModel(): Boolean {
        val modelDeleted = !modelFile().exists() || modelFile().delete()
        val vadDeleted = !vadFile().exists() || vadFile().delete()
        return modelDeleted && vadDeleted
    }

    private fun downloadHttps(
        urlString: String,
        destination: File,
        isCancelled: () -> Boolean,
        onBytesRead: (Long) -> Unit
    ) {
        var currentUrl = urlString
        var redirects = 0
        var connection: HttpURLConnection? = null

        try {
            while (redirects < MAX_REDIRECTS) {
                val url = URL(currentUrl)
                if (!url.protocol.equals("https", ignoreCase = true)) {
                    throw IOException("Refusing non-HTTPS URL")
                }
                connection = (url.openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    requestMethod = "GET"
                }
                val code = connection.responseCode
                if (code in 300..399) {
                    val location = connection.getHeaderField("Location")
                        ?: throw IOException("Redirect missing Location header")
                    currentUrl = URL(url, location).toString()
                    connection.disconnect()
                    connection = null
                    redirects++
                    continue
                }
                if (code != HttpURLConnection.HTTP_OK) {
                    throw IOException("HTTP $code while downloading model")
                }
                break
            }

            val conn = connection ?: throw IOException("Too many redirects")
            BufferedInputStream(conn.inputStream).use { input ->
                BufferedOutputStream(FileOutputStream(destination)).use { output ->
                    val buffer = ByteArray(IO_BUFFER_SIZE)
                    var total = 0L
                    while (true) {
                        if (isCancelled()) throw IOException("Download cancelled")
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        total += read
                        onBytesRead(total)
                    }
                    output.flush()
                }
            }
        } finally {
            connection?.disconnect()
        }
    }

    companion object {
        const val MODELS_DIR_NAME = "tinyasr"
        private const val IO_BUFFER_SIZE = 32 * 1024
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 60_000
        private const val MAX_REDIRECTS = 5

        val DEFAULT_ARTIFACTS: List<TinyAsrModelArtifact> = listOf(
            TinyAsrModelArtifact(
                url = "https://huggingface.co/TelegramMessenger/TinyASR/resolve/main/models/ta-te-kn-ml.tzf.gz",
                compressedFileName = "ta-te-kn-ml.tzf.gz",
                targetFileName = TinyAsrSpeechEngine.MODEL_FILE_NAME,
                expectedCompressedBytes = 38_749_394L,
                expectedCompressedSha256 = "650a602c38c3472f0edc7aed79419fa059dc1b8887dc2e49e2333503add04853"
            ),
            TinyAsrModelArtifact(
                url = "https://huggingface.co/TelegramMessenger/TinyASR/resolve/main/models/silero_vad.onnx.gz",
                compressedFileName = "silero_vad.onnx.gz",
                targetFileName = TinyAsrSpeechEngine.VAD_FILE_NAME,
                expectedCompressedBytes = 1_936_861L,
                expectedCompressedSha256 = "4f4fd094f7d05a852d037c5c190c91fd2c0b87047f4f788da63ad7322e7fbc13"
            )
        )

        fun sha256Hex(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            BufferedInputStream(FileInputStream(file)).use { input ->
                val buffer = ByteArray(IO_BUFFER_SIZE)
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    digest.update(buffer, 0, read)
                }
            }
            return digest.digest().joinToString("") { byte -> "%02x".format(byte) }
        }

        fun verifySha256(file: File, expectedHex: String): Boolean {
            if (!file.isFile) return false
            return sha256Hex(file).equals(expectedHex.trim(), ignoreCase = true)
        }

        fun gunzipToFile(gzFile: File, outFile: File) {
            GZIPInputStream(BufferedInputStream(FileInputStream(gzFile))).use { gzipIn ->
                BufferedOutputStream(FileOutputStream(outFile)).use { out ->
                    val buffer = ByteArray(IO_BUFFER_SIZE)
                    while (true) {
                        val read = gzipIn.read(buffer)
                        if (read == -1) break
                        out.write(buffer, 0, read)
                    }
                    out.flush()
                }
            }
        }
    }
}
