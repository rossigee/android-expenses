package com.expenses.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsDataStore(private val context: Context) {

    companion object {
        val SYNC_BACKEND = stringPreferencesKey("sync_backend")

        val AMQP_HOST = stringPreferencesKey("amqp_host")
        val AMQP_PORT = intPreferencesKey("amqp_port")
        val AMQP_USERNAME = stringPreferencesKey("amqp_username")
        val AMQP_PASSWORD = stringPreferencesKey("amqp_password")
        val AMQP_VIRTUAL_HOST = stringPreferencesKey("amqp_virtual_host")
        val AMQP_EXCHANGE = stringPreferencesKey("amqp_exchange")
        val AMQP_ROUTING_KEY = stringPreferencesKey("amqp_routing_key")
        val AMQP_USE_SSL = booleanPreferencesKey("amqp_use_ssl")

        val S3_ENDPOINT = stringPreferencesKey("s3_endpoint")
        val S3_REGION = stringPreferencesKey("s3_region")
        val S3_BUCKET = stringPreferencesKey("s3_bucket")
        val S3_ACCESS_KEY = stringPreferencesKey("s3_access_key")
        val S3_SECRET_KEY = stringPreferencesKey("s3_secret_key")
        val S3_USE_SSL = booleanPreferencesKey("s3_use_ssl")

        val WEBHOOK_URL = stringPreferencesKey("webhook_url")
        val WEBHOOK_AUTH_HEADER = stringPreferencesKey("webhook_auth_header")
        val WEBHOOK_RETRY_COUNT = intPreferencesKey("webhook_retry_count")

        val WEBDAV_URL = stringPreferencesKey("webdav_url")
        val WEBDAV_USERNAME = stringPreferencesKey("webdav_username")
        val WEBDAV_PASSWORD = stringPreferencesKey("webdav_password")

        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val APP_CURRENCY = stringPreferencesKey("app_currency")
    }

    val syncBackend: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[SYNC_BACKEND] ?: "amqp"
    }

    suspend fun updateSyncBackend(backend: String) {
        context.dataStore.edit { preferences ->
            preferences[SYNC_BACKEND] = backend
        }
    }

    val amqpHost: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[AMQP_HOST] ?: "localhost"
    }

    val amqpPort: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[AMQP_PORT] ?: 5672
    }

    val amqpUsername: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[AMQP_USERNAME] ?: "guest"
    }

    val amqpPassword: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[AMQP_PASSWORD] ?: "guest"
    }

    val amqpVirtualHost: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[AMQP_VIRTUAL_HOST] ?: "/"
    }

    val amqpExchange: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[AMQP_EXCHANGE] ?: "expenses"
    }

    val amqpRoutingKey: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[AMQP_ROUTING_KEY] ?: "expense.created"
    }

    val amqpUseSsl: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[AMQP_USE_SSL] ?: false
    }

    suspend fun updateAmqpHost(host: String) {
        context.dataStore.edit { preferences ->
            preferences[AMQP_HOST] = host
        }
    }

    suspend fun updateAmqpPort(port: Int) {
        context.dataStore.edit { preferences ->
            preferences[AMQP_PORT] = port
        }
    }

    suspend fun updateAmqpUsername(username: String) {
        context.dataStore.edit { preferences ->
            preferences[AMQP_USERNAME] = username
        }
    }

    suspend fun updateAmqpPassword(password: String) {
        context.dataStore.edit { preferences ->
            preferences[AMQP_PASSWORD] = password
        }
    }

    suspend fun updateAmqpVirtualHost(virtualHost: String) {
        context.dataStore.edit { preferences ->
            preferences[AMQP_VIRTUAL_HOST] = virtualHost
        }
    }

    suspend fun updateAmqpExchange(exchange: String) {
        context.dataStore.edit { preferences ->
            preferences[AMQP_EXCHANGE] = exchange
        }
    }

    suspend fun updateAmqpRoutingKey(routingKey: String) {
        context.dataStore.edit { preferences ->
            preferences[AMQP_ROUTING_KEY] = routingKey
        }
    }

    suspend fun updateAmqpUseSsl(useSsl: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[AMQP_USE_SSL] = useSsl
        }
    }

    val s3Endpoint: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[S3_ENDPOINT] ?: ""
    }

    val s3Region: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[S3_REGION] ?: "us-east-1"
    }

    val s3Bucket: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[S3_BUCKET] ?: ""
    }

    val s3AccessKey: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[S3_ACCESS_KEY] ?: ""
    }

    val s3SecretKey: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[S3_SECRET_KEY] ?: ""
    }

    val s3UseSsl: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[S3_USE_SSL] ?: true
    }

    suspend fun updateS3Endpoint(endpoint: String) {
        context.dataStore.edit { preferences ->
            preferences[S3_ENDPOINT] = endpoint
        }
    }

    suspend fun updateS3Region(region: String) {
        context.dataStore.edit { preferences ->
            preferences[S3_REGION] = region
        }
    }

    suspend fun updateS3Bucket(bucket: String) {
        context.dataStore.edit { preferences ->
            preferences[S3_BUCKET] = bucket
        }
    }

    suspend fun updateS3AccessKey(accessKey: String) {
        context.dataStore.edit { preferences ->
            preferences[S3_ACCESS_KEY] = accessKey
        }
    }

    suspend fun updateS3SecretKey(secretKey: String) {
        context.dataStore.edit { preferences ->
            preferences[S3_SECRET_KEY] = secretKey
        }
    }

    suspend fun updateS3UseSsl(useSsl: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[S3_USE_SSL] = useSsl
        }
    }

    val webhookUrl: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[WEBHOOK_URL] ?: ""
    }

    val webhookAuthHeader: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[WEBHOOK_AUTH_HEADER] ?: ""
    }

    val webhookRetryCount: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[WEBHOOK_RETRY_COUNT] ?: 3
    }

    suspend fun updateWebhookUrl(url: String) {
        context.dataStore.edit { preferences ->
            preferences[WEBHOOK_URL] = url
        }
    }

    suspend fun updateWebhookAuthHeader(authHeader: String) {
        context.dataStore.edit { preferences ->
            preferences[WEBHOOK_AUTH_HEADER] = authHeader
        }
    }

    suspend fun updateWebhookRetryCount(retryCount: Int) {
        context.dataStore.edit { preferences ->
            preferences[WEBHOOK_RETRY_COUNT] = retryCount
        }
    }

    val webdavUrl: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[WEBDAV_URL] ?: ""
    }

    val webdavUsername: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[WEBDAV_USERNAME] ?: ""
    }

    val webdavPassword: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[WEBDAV_PASSWORD] ?: ""
    }

    suspend fun updateWebdavUrl(url: String) {
        context.dataStore.edit { preferences ->
            preferences[WEBDAV_URL] = url
        }
    }

    suspend fun updateWebdavUsername(username: String) {
        context.dataStore.edit { preferences ->
            preferences[WEBDAV_USERNAME] = username
        }
    }

    suspend fun updateWebdavPassword(password: String) {
        context.dataStore.edit { preferences ->
            preferences[WEBDAV_PASSWORD] = password
        }
    }

    val appLanguage: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[APP_LANGUAGE] ?: "en"
    }

    suspend fun updateAppLanguage(language: String) {
        context.dataStore.edit { preferences ->
            preferences[APP_LANGUAGE] = language
        }
    }

    val appCurrency: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[APP_CURRENCY] ?: "THB"
    }

    suspend fun updateAppCurrency(currency: String) {
        context.dataStore.edit { preferences ->
            preferences[APP_CURRENCY] = currency
        }
    }

    suspend fun getAllSettings(): Map<String, Any> {
        val preferences = context.dataStore.data.map { it }.first()
        return mapOf(
            "syncBackend" to (preferences[SYNC_BACKEND] ?: "amqp"),
            "amqpHost" to (preferences[AMQP_HOST] ?: "localhost"),
            "amqpPort" to (preferences[AMQP_PORT] ?: 5672),
            "amqpUsername" to (preferences[AMQP_USERNAME] ?: "guest"),
            "amqpPassword" to (preferences[AMQP_PASSWORD] ?: "guest"),
            "amqpVirtualHost" to (preferences[AMQP_VIRTUAL_HOST] ?: "/"),
            "amqpExchange" to (preferences[AMQP_EXCHANGE] ?: "expenses"),
            "amqpRoutingKey" to (preferences[AMQP_ROUTING_KEY] ?: "expense.created"),
            "amqpUseSsl" to (preferences[AMQP_USE_SSL] ?: false),
            "s3Endpoint" to (preferences[S3_ENDPOINT] ?: ""),
            "s3Region" to (preferences[S3_REGION] ?: "us-east-1"),
            "s3Bucket" to (preferences[S3_BUCKET] ?: ""),
            "s3AccessKey" to (preferences[S3_ACCESS_KEY] ?: ""),
            "s3SecretKey" to (preferences[S3_SECRET_KEY] ?: ""),
            "s3UseSsl" to (preferences[S3_USE_SSL] ?: true),
            "webhookUrl" to (preferences[WEBHOOK_URL] ?: ""),
            "webhookAuthHeader" to (preferences[WEBHOOK_AUTH_HEADER] ?: ""),
            "webhookRetryCount" to (preferences[WEBHOOK_RETRY_COUNT] ?: 3),
            "webdavUrl" to (preferences[WEBDAV_URL] ?: ""),
            "webdavUsername" to (preferences[WEBDAV_USERNAME] ?: ""),
            "webdavPassword" to (preferences[WEBDAV_PASSWORD] ?: ""),
            "appLanguage" to (preferences[APP_LANGUAGE] ?: "en"),
            "appCurrency" to (preferences[APP_CURRENCY] ?: "THB")
        )
    }

    suspend fun importSettings(settings: Map<String, Any>) {
        context.dataStore.edit { preferences ->
            (settings["syncBackend"] as? String)?.let { preferences[SYNC_BACKEND] = it }
            (settings["amqpHost"] as? String)?.let { preferences[AMQP_HOST] = it }
            (settings["amqpPort"] as? Number)?.toInt()?.let { preferences[AMQP_PORT] = it }
            (settings["amqpUsername"] as? String)?.let { preferences[AMQP_USERNAME] = it }
            (settings["amqpPassword"] as? String)?.let { preferences[AMQP_PASSWORD] = it }
            (settings["amqpVirtualHost"] as? String)?.let { preferences[AMQP_VIRTUAL_HOST] = it }
            (settings["amqpExchange"] as? String)?.let { preferences[AMQP_EXCHANGE] = it }
            (settings["amqpRoutingKey"] as? String)?.let { preferences[AMQP_ROUTING_KEY] = it }
            (settings["amqpUseSsl"] as? Boolean)?.let { preferences[AMQP_USE_SSL] = it }
            (settings["s3Endpoint"] as? String)?.let { preferences[S3_ENDPOINT] = it }
            (settings["s3Region"] as? String)?.let { preferences[S3_REGION] = it }
            (settings["s3Bucket"] as? String)?.let { preferences[S3_BUCKET] = it }
            (settings["s3AccessKey"] as? String)?.let { preferences[S3_ACCESS_KEY] = it }
            (settings["s3SecretKey"] as? String)?.let { preferences[S3_SECRET_KEY] = it }
            (settings["s3UseSsl"] as? Boolean)?.let { preferences[S3_USE_SSL] = it }
            (settings["webhookUrl"] as? String)?.let { preferences[WEBHOOK_URL] = it }
            (settings["webhookAuthHeader"] as? String)?.let { preferences[WEBHOOK_AUTH_HEADER] = it }
            (settings["webhookRetryCount"] as? Number)?.toInt()?.let { preferences[WEBHOOK_RETRY_COUNT] = it }
            (settings["webdavUrl"] as? String)?.let { preferences[WEBDAV_URL] = it }
            (settings["webdavUsername"] as? String)?.let { preferences[WEBDAV_USERNAME] = it }
            (settings["webdavPassword"] as? String)?.let { preferences[WEBDAV_PASSWORD] = it }
            (settings["appLanguage"] as? String)?.let { preferences[APP_LANGUAGE] = it }
            (settings["appCurrency"] as? String)?.let { preferences[APP_CURRENCY] = it }
        }
    }
}
