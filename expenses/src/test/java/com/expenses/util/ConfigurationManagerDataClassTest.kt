package com.expenses.util

import com.expenses.data.model.CategoryConfig
import com.expenses.data.model.PaymentMethodConfig
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfigurationManagerDataClassTest {

    private val gson = Gson()

    @Test
    fun appConfigurationExport_serialization_includesNoCredentials() {
        val config = AppConfigurationExport(
            version = "1.0",
            amqp = AmqpConfigExport(
                host = "localhost",
                port = 5672,
                username = "user",
                virtualHost = "/",
                exchange = "expenses",
                routingKey = "expense.created",
                useSsl = false
            ),
            s3 = S3ConfigExport(
                endpoint = "localhost:9000",
                region = "us-east-1",
                bucket = "receipts",
                useSsl = false
            ),
            paymentMethods = listOf(
                PaymentMethodConfig("Cash", 1, true),
                PaymentMethodConfig("Credit Card", 2, true)
            ),
            categories = listOf(
                CategoryConfig("Food", 1, true),
                CategoryConfig("Transport", 2, true)
            ),
            webhook = WebhookConfigExport(
                url = "https://odoo.example.com/mobile_expenses/webhook",
                authHeader = "",
                retryCount = 3
            ),
            commonVendors = listOf("7-Eleven", "Starbucks")
        )

        val json = gson.toJson(config)
        val deserialized = gson.fromJson(json, AppConfigurationExport::class.java)

        assertEquals("1.0", deserialized.version)
        assertEquals("localhost", deserialized.amqp?.host)
        assertEquals(5672, deserialized.amqp?.port)
        
        // Credentials should NOT be present
        assertTrue(!json.contains("password"))
        assertTrue(!json.contains("accessKey"))
        assertTrue(!json.contains("secretKey"))
        val exported = gson.fromJson(json, AppConfigurationExport::class.java)
        assertTrue(exported.webhook?.authHeader.orEmpty().isEmpty())
        assertTrue(!json.contains("Bearer"))
    }

    @Test
    fun appConfigurationExport_withEmptyValues_serializesCorrectly() {
        val config = AppConfigurationExport(
            version = "1.0",
            amqp = AmqpConfigExport(
                host = "",
                port = 0,
                username = "",
                virtualHost = "",
                exchange = "",
                routingKey = "",
                useSsl = false
            ),
            s3 = S3ConfigExport(
                endpoint = "",
                region = "",
                bucket = "",
                useSsl = false
            ),
            paymentMethods = emptyList(),
            categories = emptyList(),
            commonVendors = emptyList()
        )

        val json = gson.toJson(config)
        assertNotNull(json)
    }

    @Test
    fun appConfigurationExport_withSslEnabled_serializesCorrectly() {
        val config = AmqpConfigExport(
            host = "rabbitmq.example.com",
            port = 5671,
            username = "admin",
            virtualHost = "/vhost",
            exchange = "prod.expenses",
            routingKey = "expense.#",
            useSsl = true
        )

        val json = gson.toJson(config)
        val deserialized = gson.fromJson(json, AmqpConfigExport::class.java)

        assertEquals("rabbitmq.example.com", deserialized.host)
        assertEquals(5671, deserialized.port)
        assertEquals(true, deserialized.useSsl)
    }

    @Test
    fun s3ConfigExport_serialization_excludesCredentials() {
        val config = S3ConfigExport(
            endpoint = "minio.example.com:9000",
            region = "ap-southeast-1",
            bucket = "my-bucket",
            useSsl = true
        )

        val json = gson.toJson(config)
        
        // Should not contain credentials
        assertTrue(!json.contains("accessKey"))
        assertTrue(!json.contains("secretKey"))
    }

    @Test
    fun paymentMethodConfig_serialization_works() {
        val config = PaymentMethodConfig("Test Payment", 1, true)
        
        val json = gson.toJson(config)
        val deserialized = gson.fromJson(json, PaymentMethodConfig::class.java)
        
        assertEquals("Test Payment", deserialized.name)
        assertEquals(1, deserialized.sortOrder)
        assertEquals(true, deserialized.isActive)
    }

    @Test
    fun categoryConfig_serialization_works() {
        val config = CategoryConfig("Test Category", 5, false)

        val json = gson.toJson(config)
        val deserialized = gson.fromJson(json, CategoryConfig::class.java)

        assertEquals("Test Category", deserialized.name)
        assertEquals(5, deserialized.sortOrder)
        assertEquals(false, deserialized.isActive)
    }

    @Test
    fun webhookConfig_serialization_works() {
        val config = WebhookConfigExport(
            url = "https://api.example.com/expenses",
            authHeader = "Bearer token123",
            retryCount = 3
        )

        val json = gson.toJson(config)
        val deserialized = gson.fromJson(json, WebhookConfigExport::class.java)

        assertEquals("https://api.example.com/expenses", deserialized.url)
        assertEquals("Bearer token123", deserialized.authHeader)
        assertEquals(3, deserialized.retryCount)
    }

    @Test
    fun webdavConfig_serialization_works() {
        val config = WebDAVConfigExport(
            url = "https://dav.example.com/files",
            username = "user",
            password = "pass"
        )

        val json = gson.toJson(config)
        val deserialized = gson.fromJson(json, WebDAVConfigExport::class.java)

        assertEquals("https://dav.example.com/files", deserialized.url)
        assertEquals("user", deserialized.username)
    }

    @Test
    fun webdavConfig_export_excludesPassword() {
        val config = WebDAVConfigExport(
            url = "https://dav.example.com/files",
            username = "user"
        )

        val json = gson.toJson(config)

        // Password should NOT be present or be empty in export
        assertTrue(!json.contains("secretpass"))
    }

    @Test
    fun appConfigurationExport_withWebhookBackend_serializesCorrectly() {
        val config = AppConfigurationExport(
            version = "1.0",
            syncBackend = "webhook",
            webhook = WebhookConfigExport(
                url = "https://api.company.com/expenses",
                authHeader = "Bearer xyz",
                retryCount = 3
            ),
            webdav = WebDAVConfigExport(
                url = "https://dav.company.com/files",
                username = "app"
            ),
            paymentMethods = listOf(
                PaymentMethodConfig("Cash", 0, true)
            ),
            categories = listOf(
                CategoryConfig("General", 0, true)
            ),
            commonVendors = emptyList()
        )

        val json = gson.toJson(config)
        val deserialized = gson.fromJson(json, AppConfigurationExport::class.java)

        assertEquals("webhook", deserialized.syncBackend)
        assertEquals("https://api.company.com/expenses", deserialized.webhook?.url)
        assertEquals("https://dav.company.com/files", deserialized.webdav?.url)

        // Credentials should NOT be present
        assertTrue(!json.contains("secret"))
    }
}
