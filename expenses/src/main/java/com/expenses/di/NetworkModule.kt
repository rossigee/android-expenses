package com.expenses.di

import com.expenses.data.local.SettingsDataStore
import com.expenses.data.remote.AmqpClient
import com.expenses.data.remote.AmqpConfig
import com.expenses.data.remote.MinioClient
import com.expenses.data.remote.MinioConfig
import com.expenses.data.remote.NoOpReceiptAnalyzer
import com.expenses.data.remote.ReceiptAnalyzer
import com.expenses.data.remote.WebhookClient
import com.expenses.data.remote.WebhookConfig
import com.expenses.data.remote.WebDAVClient
import com.expenses.data.remote.WebDAVConfig
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideReceiptAnalyzer(): ReceiptAnalyzer {
        // Seam for the LocalAI vision round-trip; no-op until it is wired up.
        return NoOpReceiptAnalyzer()
    }

    @Provides
    @Singleton
    fun provideGson(): Gson {
        return GsonBuilder()
            .setDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
            .create()
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
            .writeTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
            .build()
    }

    @Provides
    fun provideAmqpConfig(settingsDataStore: SettingsDataStore): AmqpConfig {
        // Not cached: workers are re-created per run, so this reads the current settings
        return runBlocking {
            AmqpConfig(
            host = settingsDataStore.amqpHost.first(),
            port = settingsDataStore.amqpPort.first(),
            username = settingsDataStore.amqpUsername.first(),
            password = settingsDataStore.amqpPassword.first(),
            virtualHost = settingsDataStore.amqpVirtualHost.first(),
            exchange = settingsDataStore.amqpExchange.first(),
            routingKey = settingsDataStore.amqpRoutingKey.first(),
            useSsl = settingsDataStore.amqpUseSsl.first()
        )
        }
    }

    @Provides
    fun provideAmqpClient(
        config: AmqpConfig,
        gson: Gson
    ): AmqpClient {
        return AmqpClient(config, gson)
    }

    @Provides
    fun provideMinioConfig(settingsDataStore: SettingsDataStore): MinioConfig {
        // Not cached: workers are re-created per run, so this reads the current settings
        return runBlocking {
            MinioConfig(
            endpoint = settingsDataStore.s3Endpoint.first(),
            region = settingsDataStore.s3Region.first(),
            bucket = settingsDataStore.s3Bucket.first(),
            accessKey = settingsDataStore.s3AccessKey.first(),
            secretKey = settingsDataStore.s3SecretKey.first(),
            useSsl = settingsDataStore.s3UseSsl.first()
        )
        }
    }

    @Provides
    fun provideMinioClient(config: MinioConfig): MinioClient {
        return MinioClient(config)
    }

    @Provides
    fun provideWebhookConfig(settingsDataStore: SettingsDataStore): WebhookConfig {
        // Not cached: workers are re-created per run, so this reads the current settings
        return runBlocking {
            WebhookConfig(
            url = settingsDataStore.webhookUrl.first(),
            authHeader = settingsDataStore.webhookAuthHeader.first(),
            retryCount = settingsDataStore.webhookRetryCount.first()
        )
        }
    }

    @Provides
    fun provideWebhookClient(
        config: WebhookConfig,
        gson: Gson,
        okHttpClient: OkHttpClient
    ): WebhookClient {
        return WebhookClient(config, gson, okHttpClient)
    }

    @Provides
    fun provideWebDAVConfig(settingsDataStore: SettingsDataStore): WebDAVConfig {
        // Not cached: workers are re-created per run, so this reads the current settings
        return runBlocking {
            WebDAVConfig(
            url = settingsDataStore.webdavUrl.first(),
            username = settingsDataStore.webdavUsername.first(),
            password = settingsDataStore.webdavPassword.first()
        )
        }
    }

    @Provides
    fun provideWebDAVClient(
        config: WebDAVConfig,
        okHttpClient: OkHttpClient
    ): WebDAVClient {
        return WebDAVClient(config, okHttpClient)
    }
}
