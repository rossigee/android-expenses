package com.expenses.util

import com.expenses.data.local.CommonVendorsDataStore
import com.expenses.data.local.SettingsDataStore
import com.expenses.data.local.entity.Category
import com.expenses.data.local.entity.PaymentMethod
import com.expenses.data.model.*
import com.expenses.data.repository.CategoryRepository
import com.expenses.data.repository.PaymentMethodRepository
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

data class AppConfigurationExport(
    val version: String = "1.0",
    val syncBackend: String = "amqp",
    val amqp: AmqpConfigExport? = null,
    val s3: S3ConfigExport? = null,
    val webhook: WebhookConfigExport? = null,
    val webdav: WebDAVConfigExport? = null,
    val paymentMethods: List<PaymentMethodConfig>,
    val categories: List<CategoryConfig>,
    val commonVendors: List<String>
)

data class AmqpConfigExport(
    val host: String,
    val port: Int,
    val username: String,
    val virtualHost: String,
    val exchange: String,
    val routingKey: String,
    val useSsl: Boolean
)

data class S3ConfigExport(
    val endpoint: String,
    val region: String,
    val bucket: String,
    val useSsl: Boolean
)

data class WebhookConfigExport(
    val url: String,
    val authHeader: String,
    val retryCount: Int
)

data class WebDAVConfigExport(
    val url: String,
    val username: String,
    val password: String = ""
)

@Singleton
class ConfigurationManager @Inject constructor(
    private val settingsDataStore: SettingsDataStore,
    private val paymentMethodRepository: PaymentMethodRepository,
    private val categoryRepository: CategoryRepository,
    private val commonVendorsDataStore: CommonVendorsDataStore,
    private val gson: Gson
) {

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        // Do not follow HTTPS -> HTTP downgrade redirects when fetching config
        .followSslRedirects(false)
        .build()

    /**
     * Export current configuration to JSON string (excludes credentials)
     */
    suspend fun exportConfiguration(): String = withContext(Dispatchers.IO) {
        val settings = settingsDataStore.getAllSettings()
        val paymentMethods = paymentMethodRepository.exportPaymentMethods()
        val categories = categoryRepository.exportCategories()
        val vendors = commonVendorsDataStore.exportVendors()

        val config = AppConfigurationExport(
            version = "1.0",
            syncBackend = settings["syncBackend"] as? String ?: "amqp",
            amqp = AmqpConfigExport(
                host = settings["amqpHost"] as? String ?: "",
                port = settings["amqpPort"] as? Int ?: 5672,
                username = settings["amqpUsername"] as? String ?: "",
                virtualHost = settings["amqpVirtualHost"] as? String ?: "/",
                exchange = settings["amqpExchange"] as? String ?: "",
                routingKey = settings["amqpRoutingKey"] as? String ?: "",
                useSsl = settings["amqpUseSsl"] as? Boolean ?: false
            ),
            s3 = S3ConfigExport(
                endpoint = settings["s3Endpoint"] as? String ?: "",
                region = settings["s3Region"] as? String ?: "us-east-1",
                bucket = settings["s3Bucket"] as? String ?: "",
                useSsl = settings["s3UseSsl"] as? Boolean ?: false
            ),
            webhook = WebhookConfigExport(
                url = settings["webhookUrl"] as? String ?: "",
                // Never export the webhook credential; re-entered on import via QR pairing
                authHeader = "",
                retryCount = settings["webhookRetryCount"] as? Int ?: 3
            ),
            webdav = WebDAVConfigExport(
                url = settings["webdavUrl"] as? String ?: "",
                username = settings["webdavUsername"] as? String ?: ""
            ),
            paymentMethods = paymentMethods.map {
                PaymentMethodConfig(
                    name = it.name,
                    sortOrder = it.sortOrder,
                    isActive = it.isActive
                )
            },
            categories = categories.map {
                CategoryConfig(
                    name = it.name,
                    sortOrder = it.sortOrder,
                    isActive = it.isActive
                )
            },
            commonVendors = vendors
        )

        gson.toJson(config)
    }

    /**
     * Import configuration from JSON string (excludes credentials - existing credentials preserved)
     */
    suspend fun importConfiguration(jsonString: String): ImportResult = withContext(Dispatchers.IO) {
        try {
            val config = gson.fromJson(jsonString, AppConfigurationExport::class.java)
                ?: return@withContext ImportResult.Error("Invalid JSON format")

            // Validate configuration
            val validation = validateExportConfiguration(config)
            if (!validation.isValid) {
                return@withContext ImportResult.Error(validation.errorMessage ?: "Validation failed")
            }

            // Get existing settings to preserve credentials
            val existingSettings = settingsDataStore.getAllSettings()

            // Import settings (preserve existing credentials)
            val settingsMap = mutableMapOf<String, Any>(
                "syncBackend" to config.syncBackend
            )

            config.amqp?.let { amqp ->
                settingsMap["amqpHost"] = amqp.host
                settingsMap["amqpPort"] = amqp.port
                settingsMap["amqpUsername"] = amqp.username
                settingsMap["amqpPassword"] = (existingSettings["amqpPassword"] as? String ?: "")
                settingsMap["amqpVirtualHost"] = amqp.virtualHost
                settingsMap["amqpExchange"] = amqp.exchange
                settingsMap["amqpRoutingKey"] = amqp.routingKey
                settingsMap["amqpUseSsl"] = amqp.useSsl
            }

            config.s3?.let { s3 ->
                settingsMap["s3Endpoint"] = s3.endpoint
                settingsMap["s3Region"] = s3.region
                settingsMap["s3Bucket"] = s3.bucket
                settingsMap["s3AccessKey"] = (existingSettings["s3AccessKey"] as? String ?: "")
                settingsMap["s3SecretKey"] = (existingSettings["s3SecretKey"] as? String ?: "")
                settingsMap["s3UseSsl"] = s3.useSsl
            }

            config.webhook?.let { webhook ->
                settingsMap["webhookUrl"] = webhook.url
                settingsMap["webhookAuthHeader"] = webhook.authHeader.ifBlank {
                    existingSettings["webhookAuthHeader"] as? String ?: ""
                }
                settingsMap["webhookRetryCount"] = webhook.retryCount
            }

            config.webdav?.let { webdav ->
                settingsMap["webdavUrl"] = webdav.url
                settingsMap["webdavUsername"] = webdav.username
                settingsMap["webdavPassword"] = webdav.password.ifBlank { existingSettings["webdavPassword"] as? String ?: "" }
            }

            // Import payment methods
            val paymentMethods = config.paymentMethods.map {
                PaymentMethod(
                    name = it.name,
                    sortOrder = it.sortOrder,
                    isActive = it.isActive
                )
            }
            paymentMethodRepository.importPaymentMethods(paymentMethods)

            // Import categories
            val categories = config.categories.map {
                Category(
                    name = it.name,
                    sortOrder = it.sortOrder,
                    isActive = it.isActive
                )
            }
            categoryRepository.importCategories(categories)

            // Import vendors
            commonVendorsDataStore.importVendors(config.commonVendors)

            // Apply settings last so a repository failure above leaves the
            // running configuration untouched
            settingsDataStore.importSettings(settingsMap)

            ImportResult.Success(
                paymentMethodsCount = paymentMethods.size,
                categoriesCount = categories.size,
                vendorsCount = config.commonVendors.size
            )
        } catch (e: JsonSyntaxException) {
            ImportResult.Error("Invalid JSON format: ${e.message}")
        } catch (e: Exception) {
            ImportResult.Error("Import failed: ${e.message}")
        }
    }

    /**
     * Fetch configuration from URL (QR code)
     */
    suspend fun fetchConfigurationFromUrl(url: String): FetchResult = withContext(Dispatchers.IO) {
        try {
            // Validate URL (must be HTTPS)
            if (!url.startsWith("https://")) {
                return@withContext FetchResult.Error("Only HTTPS URLs are allowed")
            }

            val request = Request.Builder()
                .url(url)
                .build()

            val response = okHttpClient.newCall(request).execute()

            if (!response.isSuccessful) {
                return@withContext FetchResult.Error("HTTP ${response.code}: ${response.message}")
            }

            val jsonString = response.body.string()
                .ifEmpty { return@withContext FetchResult.Error("Empty response") }

            FetchResult.Success(jsonString)
        } catch (e: IOException) {
            FetchResult.Error("Network error: ${e.message}")
        } catch (e: Exception) {
            FetchResult.Error("Fetch failed: ${e.message}")
        }
    }

    /**
     * Validate exported configuration (without credentials) before import
     */
    private fun validateExportConfiguration(config: AppConfigurationExport): ValidationResult {
        // Check version
        if (config.version != "1.0") {
            return ValidationResult(false, "Unsupported configuration version: ${config.version}")
        }

        if (config.syncBackend != "amqp" && config.syncBackend != "webhook") {
            return ValidationResult(false, "Unsupported sync backend: " + config.syncBackend)
        }

        // Validate based on sync backend
        if (config.syncBackend == "amqp") {
            config.amqp?.let { amqp ->
                if (amqp.host.isBlank()) {
                    return ValidationResult(false, "AMQP host cannot be empty")
                }
                if (amqp.port !in 1..65535) {
                    return ValidationResult(false, "Invalid AMQP port: ${amqp.port}")
                }
            } ?: return ValidationResult(false, "AMQP configuration is required for amqp backend")
        } else if (config.syncBackend == "webhook") {
            config.webhook?.let { webhook ->
                if (webhook.url.isBlank()) {
                    return ValidationResult(false, "Webhook URL cannot be empty")
                }
                // A blank auth header means "keep the existing credential"
                // (e.g. re-importing an exported, credential-free config)
            } ?: return ValidationResult(false, "Webhook configuration is required for webhook backend")

            config.webdav?.let { webdav ->
                if (webdav.url.isBlank()) {
                    return ValidationResult(false, "WebDAV URL cannot be empty")
                }
            } ?: return ValidationResult(false, "WebDAV configuration is required for webhook backend")
        }

        // Validate payment methods
        if (config.paymentMethods.isEmpty()) {
            return ValidationResult(false, "At least one payment method is required")
        }
        if (config.paymentMethods.any { it.name.isBlank() }) {
            return ValidationResult(false, "Payment method names cannot be empty")
        }

        // Validate categories
        if (config.categories.isEmpty()) {
            return ValidationResult(false, "At least one category is required")
        }
        if (config.categories.any { it.name.isBlank() }) {
            return ValidationResult(false, "Category names cannot be empty")
        }

        return ValidationResult(true)
    }
}

sealed class ImportResult {
    data class Success(
        val paymentMethodsCount: Int,
        val categoriesCount: Int,
        val vendorsCount: Int
    ) : ImportResult()
    data class Error(val message: String) : ImportResult()
}

sealed class FetchResult {
    data class Success(val jsonString: String) : FetchResult()
    data class Error(val message: String) : FetchResult()
}

data class ValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null
)
