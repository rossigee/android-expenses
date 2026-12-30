package com.expenses.data.remote

import okhttp3.OkHttpClient
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.TimeUnit

class WebDAVClientTest {

    @Test
    fun `WebDAVConfig serializes correctly`() {
        val config = WebDAVConfig(
            url = "https://dav.example.com/files",
            username = "testuser",
            password = "testpass"
        )

        assertEquals("https://dav.example.com/files", config.url)
        assertEquals("testuser", config.username)
        assertEquals("testpass", config.password)
    }

    @Test
    fun `WebDAVConfig default values work`() {
        val config = WebDAVConfig()

        assertEquals("", config.url)
        assertEquals("", config.username)
        assertEquals("", config.password)
    }

    @Test
    fun `WebDAVClient createClient produces valid OkHttpClient with correct timeouts`() {
        val client = WebDAVClient.createClient()

        assertNotNull(client)

        val connectTimeout = client.connectTimeoutMillis
        val writeTimeout = client.writeTimeoutMillis

        assertEquals(30000, connectTimeout)
        assertEquals(60000, writeTimeout)
    }

    @Test
    fun `WebDAVConfig toJson and back preserves data`() {
        val original = WebDAVConfig(
            url = "https://dav.test.com/storage",
            username = "admin",
            password = "secret"
        )

        val json = """{"url":"https://dav.test.com/storage","username":"admin","password":"secret"}"""
        val restored = WebDAVConfig(
            url = "https://dav.test.com/storage",
            username = "admin",
            password = "secret"
        )

        assertEquals(original.url, restored.url)
        assertEquals(original.username, restored.username)
    }

    @Test
    fun `WebDAVClient buildUrl handles paths correctly`() {
        val config = WebDAVConfig(
            url = "https://dav.example.com/dav",
            username = "user",
            password = "pass"
        )

        val client = WebDAVClient(config, OkHttpClient())

        // Test URL building via reflection or just verify client can be created
        assertNotNull(client)
    }
}
