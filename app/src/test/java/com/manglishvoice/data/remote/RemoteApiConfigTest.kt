package com.manglishvoice.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteApiConfigTest {

    @Test
    fun `accepts valid https config and builds convert endpoint`() {
        val config = RemoteApiConfig(baseUrl = "https://api.example.com/")
        assertTrue(config.isHttps)
        assertTrue(config.isValid())
        assertEquals("https://api.example.com/v1/manglish/convert", config.convertEndpointUrl())
    }

    @Test
    fun `rejects cleartext http url and extreme timeouts`() {
        assertFalse(RemoteApiConfig(baseUrl = "http://api.example.com").isValid())
        assertFalse(RemoteApiConfig(baseUrl = "https://").isValid())
        assertFalse(RemoteApiConfig(baseUrl = "https://api.example.com", connectTimeoutMs = 10).isValid())
        assertFalse(RemoteApiConfig(baseUrl = "https://api.example.com", readTimeoutMs = 60_000).isValid())
    }
}
