package com.manglishvoice.speech

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechErrorMapperTest {

    @Test
    fun `maps standard Android SpeechRecognizer error codes accurately`() {
        assertEquals(SpeechError.Timeout, SpeechErrorMapper.fromAndroidCode(SpeechErrorMapper.ERROR_NETWORK_TIMEOUT))
        assertEquals(SpeechError.NetworkError, SpeechErrorMapper.fromAndroidCode(SpeechErrorMapper.ERROR_NETWORK))
        assertEquals(SpeechError.NetworkError, SpeechErrorMapper.fromAndroidCode(SpeechErrorMapper.ERROR_SERVER_DISCONNECTED))
        assertEquals(SpeechError.AudioError, SpeechErrorMapper.fromAndroidCode(SpeechErrorMapper.ERROR_AUDIO))
        assertEquals(SpeechError.ServerError, SpeechErrorMapper.fromAndroidCode(SpeechErrorMapper.ERROR_SERVER))
        assertEquals(SpeechError.ServerError, SpeechErrorMapper.fromAndroidCode(SpeechErrorMapper.ERROR_TOO_MANY_REQUESTS))
        assertEquals(SpeechError.ClientError, SpeechErrorMapper.fromAndroidCode(SpeechErrorMapper.ERROR_CLIENT))
        assertEquals(SpeechError.NoSpeech, SpeechErrorMapper.fromAndroidCode(SpeechErrorMapper.ERROR_SPEECH_TIMEOUT))
        assertEquals(SpeechError.NoSpeech, SpeechErrorMapper.fromAndroidCode(SpeechErrorMapper.ERROR_NO_MATCH))
        assertEquals(SpeechError.AudioBusy, SpeechErrorMapper.fromAndroidCode(SpeechErrorMapper.ERROR_RECOGNIZER_BUSY))
        assertEquals(SpeechError.PermissionDenied, SpeechErrorMapper.fromAndroidCode(SpeechErrorMapper.ERROR_INSUFFICIENT_PERMISSIONS))
        assertEquals(SpeechError.LanguageUnsupported, SpeechErrorMapper.fromAndroidCode(SpeechErrorMapper.ERROR_LANGUAGE_NOT_SUPPORTED))
        assertEquals(SpeechError.LanguageUnsupported, SpeechErrorMapper.fromAndroidCode(SpeechErrorMapper.ERROR_LANGUAGE_UNAVAILABLE))
    }

    @Test
    fun `maps unrecognized error code to Unknown preserving code`() {
        val result = SpeechErrorMapper.fromAndroidCode(99)
        assertTrue(result is SpeechError.Unknown)
        assertEquals(99, (result as SpeechError.Unknown).code)
    }
}
