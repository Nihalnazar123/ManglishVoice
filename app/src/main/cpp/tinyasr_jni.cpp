#include <jni.h>
#include <cstdint>
#include <cstring>
#include "tinyasr.h"

namespace {

void writeError(JNIEnv *env, jobjectArray errorOut, const char *message) {
    if (errorOut == nullptr || env->GetArrayLength(errorOut) < 1) {
        return;
    }
    jstring jmsg = env->NewStringUTF(message != nullptr ? message : "Unknown TinyASR error");
    env->SetObjectArrayElement(errorOut, 0, jmsg);
    env->DeleteLocalRef(jmsg);
}

}  // namespace

extern "C" {

JNIEXPORT jint JNICALL
Java_com_manglishvoice_speech_TinyAsrNative_version(JNIEnv *, jobject) {
    return static_cast<jint>(tinyasr_version());
}

JNIEXPORT jlong JNICALL
Java_com_manglishvoice_speech_TinyAsrNative_loadModelFiles(
    JNIEnv *env,
    jobject,
    jstring asrPath,
    jstring vadPath,
    jobjectArray errorOut
) {
    if (asrPath == nullptr || vadPath == nullptr) {
        writeError(env, errorOut, "Model or VAD path is null");
        return 0;
    }
    const char *cAsr = env->GetStringUTFChars(asrPath, nullptr);
    const char *cVad = env->GetStringUTFChars(vadPath, nullptr);
    char err[512] = {0};

    tinyasr_models *models = tinyasr_load_file(cAsr, cVad, err, sizeof(err));

    env->ReleaseStringUTFChars(asrPath, cAsr);
    env->ReleaseStringUTFChars(vadPath, cVad);

    if (models == nullptr) {
        writeError(env, errorOut, err[0] != '\0' ? err : "tinyasr_load_file failed");
        return 0;
    }
    return reinterpret_cast<jlong>(models);
}

JNIEXPORT void JNICALL
Java_com_manglishvoice_speech_TinyAsrNative_freeModels(JNIEnv *, jobject, jlong modelHandle) {
    if (modelHandle == 0) return;
    tinyasr_free(reinterpret_cast<tinyasr_models *>(modelHandle));
}

JNIEXPORT void JNICALL
Java_com_manglishvoice_speech_TinyAsrNative_setThreads(
    JNIEnv *,
    jobject,
    jlong modelHandle,
    jint threads
) {
    if (modelHandle == 0) return;
    const uint32_t safeThreads = threads > 0 ? static_cast<uint32_t>(threads) : 1u;
    tinyasr_set_threads(reinterpret_cast<tinyasr_models *>(modelHandle), safeThreads);
}

JNIEXPORT jlong JNICALL
Java_com_manglishvoice_speech_TinyAsrNative_sessionNew(
    JNIEnv *env,
    jobject,
    jlong modelHandle,
    jstring lang,
    jint beam,
    jint lowCpu,
    jobjectArray errorOut
) {
    if (modelHandle == 0 || lang == nullptr) {
        writeError(env, errorOut, "Invalid model handle or language");
        return 0;
    }
    const char *cLang = env->GetStringUTFChars(lang, nullptr);
    char err[512] = {0};

    tinyasr_session *session = tinyasr_session_new(
        reinterpret_cast<const tinyasr_models *>(modelHandle),
        cLang,
        nullptr,
        beam > 0 ? static_cast<uint32_t>(beam) : 0u,
        lowCpu != 0 ? 1 : 0,
        err,
        sizeof(err)
    );

    env->ReleaseStringUTFChars(lang, cLang);

    if (session == nullptr) {
        writeError(env, errorOut, err[0] != '\0' ? err : "tinyasr_session_new failed");
        return 0;
    }
    return reinterpret_cast<jlong>(session);
}

JNIEXPORT jstring JNICALL
Java_com_manglishvoice_speech_TinyAsrNative_sessionPush(
    JNIEnv *env,
    jobject,
    jlong sessionHandle,
    jfloatArray pcm,
    jint length
) {
    if (sessionHandle == 0 || pcm == nullptr || length <= 0) {
        return nullptr;
    }
    const jsize arrLen = env->GetArrayLength(pcm);
    const jsize safeLen = length < arrLen ? length : arrLen;
    if (safeLen <= 0) return nullptr;

    jfloat *samples = env->GetFloatArrayElements(pcm, nullptr);
    if (samples == nullptr) return nullptr;

    const char *json = tinyasr_session_push(
        reinterpret_cast<tinyasr_session *>(sessionHandle),
        reinterpret_cast<const float *>(samples),
        static_cast<size_t>(safeLen)
    );
    env->ReleaseFloatArrayElements(pcm, samples, JNI_ABORT);

    if (json == nullptr) return nullptr;
    return env->NewStringUTF(json);
}

JNIEXPORT jstring JNICALL
Java_com_manglishvoice_speech_TinyAsrNative_sessionFinish(
    JNIEnv *env,
    jobject,
    jlong sessionHandle
) {
    if (sessionHandle == 0) return nullptr;
    const char *json = tinyasr_session_finish(reinterpret_cast<tinyasr_session *>(sessionHandle));
    if (json == nullptr) return nullptr;
    return env->NewStringUTF(json);
}

JNIEXPORT void JNICALL
Java_com_manglishvoice_speech_TinyAsrNative_sessionFree(JNIEnv *, jobject, jlong sessionHandle) {
    if (sessionHandle == 0) return;
    tinyasr_session_free(reinterpret_cast<tinyasr_session *>(sessionHandle));
}

}  // extern "C"
