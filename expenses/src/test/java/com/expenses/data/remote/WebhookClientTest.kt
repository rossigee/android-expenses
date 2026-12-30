package com.expenses.data.remote

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import org.junit.Assert.*
import org.junit.Test

class WebhookClientTest {

    private val gson = GsonBuilder()
        .setDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
        .create()

    @Test
    fun `WebhookConfig serializes correctly`() {
        val config = WebhookConfig(
            url = "https://api.example.com/expenses",
            authHeader = "Bearer token123",
            retryCount = 3
        )

        val json = gson.toJson(config)
        val deserialized = gson.fromJson(json, WebhookConfig::class.java)

        assertEquals("https://api.example.com/expenses", deserialized.url)
        assertEquals("Bearer token123", deserialized.authHeader)
        assertEquals(3, deserialized.retryCount)
    }

    @Test
    fun `WebhookConfig default values work`() {
        val config = WebhookConfig()

        assertEquals("", config.url)
        assertEquals("", config.authHeader)
        assertEquals(3, config.retryCount)
    }

    @Test
    fun `WebhookClient createClient produces valid OkHttpClient`() {
        val client = WebhookClient.createClient()

        assertNotNull(client)
    }

    @Test
    fun `WebhookConfig toJson and back preserves data`() {
        val original = WebhookConfig(
            url = "https://webhook.test.com/endpoint",
            authHeader = "Basic dXNlcjpwYXNz",
            retryCount = 5
        )

        val json = gson.toJson(original)
        val restored = gson.fromJson(json, WebhookConfig::class.java)

        assertEquals(original.url, restored.url)
        assertEquals(original.authHeader, restored.authHeader)
        assertEquals(original.retryCount, restored.retryCount)
    }
}
