package com.manglishvoice.speech

/**
 * Low-level JNI bridge to `libtinyasr_jni.so` (wrapping TinyASR C API v10).
 *
 * All functions are safe to call only when [isLoaded] returns `true`. Pointer handles are opaque
 * `Long` values (`0L` denotes an invalid/unloaded handle).
 */
internal object TinyAsrNative {
    val isLoaded: Boolean by lazy {
        try {
            System.loadLibrary("tinyasr_jni")
            true
        } catch (_: UnsatisfiedLinkError) {
            false
        }
    }

    external fun version(): Int
    external fun loadModelFiles(asrPath: String, vadPath: String, errorOut: Array<String?>): Long
    external fun freeModels(modelHandle: Long)
    external fun setThreads(modelHandle: Long, threads: Int)
    external fun sessionNew(
        modelHandle: Long,
        lang: String,
        beam: Int,
        lowCpu: Int,
        errorOut: Array<String?>
    ): Long
    external fun sessionPush(sessionHandle: Long, pcm: FloatArray, length: Int): String?
    external fun sessionFinish(sessionHandle: Long): String?
    external fun sessionFree(sessionHandle: Long)
}
