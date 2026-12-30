package com.expenses.data.model

data class AppConfiguration(
    val version: String = "1.0",
    val syncBackend: String = "amqp",
    val amqp: AmqpConfig? = null,
    val s3: S3Config? = null,
    val webhook: WebhookConfig? = null,
    val webdav: WebDAVConfig? = null,
    val paymentMethods: List<PaymentMethodConfig>,
    val categories: List<CategoryConfig>,
    val commonVendors: List<String>
)

data class AmqpConfig(
    val host: String = "",
    val port: Int = 5672,
    val username: String = "guest",
    val password: String = "guest",
    val virtualHost: String = "/",
    val exchange: String = "expenses",
    val routingKey: String = "expense.created",
    val useSsl: Boolean = false
)

data class S3Config(
    val endpoint: String = "",
    val region: String = "us-east-1",
    val bucket: String = "",
    val accessKey: String = "",
    val secretKey: String = "",
    val useSsl: Boolean = true
)

data class WebhookConfig(
    val url: String = "",
    val authHeader: String = "",
    val retryCount: Int = 3
)

data class WebDAVConfig(
    val url: String = "",
    val username: String = "",
    val password: String = ""
)

data class PaymentMethodConfig(
    val name: String,
    val sortOrder: Int,
    val isActive: Boolean = true
)

data class CategoryConfig(
    val name: String,
    val sortOrder: Int,
    val isActive: Boolean = true
)
