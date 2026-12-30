package com.manglishvoice.speech

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeechModeRouterTest {

    private val router = SpeechModeRouter()

    @Test
    fun `offline mode never silently falls back to online`() {
        val missingPack = router.resolve(
            mode = RecognitionMode.OFFLINE,
            isOnlineAvailable = true,
            offlineAvailability = OfflineAvailability.LanguagePackMissing
        )
        assertEquals(RouteDecision.Blocked(SpeechError.LanguageUnsupported), missingPack)

        val missingModel = router.resolve(
            mode = RecognitionMode.OFFLINE,
            isOnlineAvailable = true,
            offlineAvailability = OfflineAvailability.ModelNotInstalled
        )
        assertEquals(RouteDecision.Blocked(SpeechError.LanguageUnsupported), missingModel)

        val unsupported = router.resolve(
            mode = RecognitionMode.OFFLINE,
            isOnlineAvailable = true,
            offlineAvailability = OfflineAvailability.UnsupportedDevice
        )
        assertEquals(RouteDecision.Blocked(SpeechError.RecognizerUnavailable), unsupported)
    }

    @Test
    fun `offline mode succeeds when verified offline provider is available`() {
        val decision = router.resolve(
            mode = RecognitionMode.OFFLINE,
            isOnlineAvailable = false,
            offlineAvailability = OfflineAvailability.Available("android-soda-ml-IN")
        )
        assertEquals(RouteDecision.UseOffline("android-soda-ml-IN"), decision)
    }

    @Test
    fun `auto mode prefers offline when available and falls back to online otherwise`() {
        val offline = router.resolve(
            mode = RecognitionMode.AUTO,
            isOnlineAvailable = true,
            offlineAvailability = OfflineAvailability.Available("android-soda-ml-IN")
        )
        assertEquals(RouteDecision.UseOffline("android-soda-ml-IN"), offline)

        val online = router.resolve(
            mode = RecognitionMode.AUTO,
            isOnlineAvailable = true,
            offlineAvailability = OfflineAvailability.LanguagePackMissing
        )
        assertEquals(RouteDecision.UseOnline, online)

        val none = router.resolve(
            mode = RecognitionMode.AUTO,
            isOnlineAvailable = false,
            offlineAvailability = OfflineAvailability.LanguagePackMissing
        )
        assertEquals(RouteDecision.Blocked(SpeechError.LanguageUnsupported), none)
    }

    @Test
    fun `online mode respects online availability`() {
        assertEquals(
            RouteDecision.UseOnline,
            router.resolve(RecognitionMode.ONLINE, true, OfflineAvailability.Available("x"))
        )
        assertEquals(
            RouteDecision.Blocked(SpeechError.RecognizerUnavailable),
            router.resolve(RecognitionMode.ONLINE, false, OfflineAvailability.Available("x"))
        )
    }
}
