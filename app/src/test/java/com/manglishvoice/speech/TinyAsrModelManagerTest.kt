package com.manglishvoice.speech

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.zip.GZIPOutputStream

class TinyAsrModelManagerTest {

    @get:Rule
    val tempDir = TemporaryFolder()

    @Test
    fun `sha256Hex and verifySha256 match known payload`() {
        val file = tempDir.newFile("sample.bin")
        file.writeBytes("manglish".toByteArray())

        val actual = TinyAsrModelManager.sha256Hex(file)
        assertTrue(TinyAsrModelManager.verifySha256(file, actual.uppercase()))
        assertFalse(TinyAsrModelManager.verifySha256(file, "0".repeat(64)))
    }

    @Test
    fun `gunzipToFile decompresses valid archive`() {
        val gz = tempDir.newFile("payload.gz")
        val payload = "malayalam-offline-model".repeat(50).toByteArray()
        GZIPOutputStream(FileOutputStream(gz)).use { it.write(payload) }

        val out = File(tempDir.root, "payload.bin")
        TinyAsrModelManager.gunzipToFile(gz, out)

        assertTrue(out.isFile)
        assertEquals(payload.size.toLong(), out.length())
    }

    @Test(expected = IOException::class)
    fun `gunzipToFile rejects corrupt archive`() {
        val bad = tempDir.newFile("bad.gz")
        bad.writeBytes("not a valid gzip stream".toByteArray())
        TinyAsrModelManager.gunzipToFile(bad, File(tempDir.root, "out.bin"))
    }

    @Test
    fun `isModelInstalled and deleteModel manage both required files`() {
        val dir = tempDir.newFolder("tinyasr")
        val manager = TinyAsrModelManager(dir)

        assertFalse(manager.isModelInstalled())
        assertEquals(OfflineModelState.NotInstalled, manager.currentState())

        // Only model file present -> still not installed until VAD exists.
        manager.modelFile().writeBytes(ByteArray(1024))
        assertFalse(manager.isModelInstalled())

        manager.vadFile().writeBytes(ByteArray(512))
        assertTrue(manager.isModelInstalled())
        assertEquals(1536L, manager.installedSizeBytes())
        assertTrue(manager.currentState() is OfflineModelState.Installed)

        assertTrue(manager.deleteModel())
        assertFalse(manager.isModelInstalled())
        assertEquals(OfflineModelState.NotInstalled, manager.currentState())
    }
}
