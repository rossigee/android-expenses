package com.expenses.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expenses.data.local.SettingsDataStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    val amqpHost: StateFlow<String> = settingsDataStore.amqpHost.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "localhost"
    )

    val amqpPort: StateFlow<Int> = settingsDataStore.amqpPort.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 5672
    )

    val amqpUsername: StateFlow<String> = settingsDataStore.amqpUsername.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "guest"
    )

    val amqpPassword: StateFlow<String> = settingsDataStore.amqpPassword.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "guest"
    )

    val amqpVirtualHost: StateFlow<String> = settingsDataStore.amqpVirtualHost.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "/"
    )

    val amqpExchange: StateFlow<String> = settingsDataStore.amqpExchange.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "expenses"
    )

    val amqpRoutingKey: StateFlow<String> = settingsDataStore.amqpRoutingKey.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "expense.created"
    )

    val amqpUseSsl: StateFlow<Boolean> = settingsDataStore.amqpUseSsl.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val s3Endpoint: StateFlow<String> = settingsDataStore.s3Endpoint.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ""
    )

    val s3Region: StateFlow<String> = settingsDataStore.s3Region.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "us-east-1"
    )

    val s3Bucket: StateFlow<String> = settingsDataStore.s3Bucket.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ""
    )

    val s3AccessKey: StateFlow<String> = settingsDataStore.s3AccessKey.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ""
    )

    val s3SecretKey: StateFlow<String> = settingsDataStore.s3SecretKey.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ""
    )

    val s3UseSsl: StateFlow<Boolean> = settingsDataStore.s3UseSsl.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val syncBackend: StateFlow<String> = settingsDataStore.syncBackend.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "amqp"
    )

    val webhookUrl: StateFlow<String> = settingsDataStore.webhookUrl.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ""
    )

    val webhookAuthHeader: StateFlow<String> = settingsDataStore.webhookAuthHeader.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ""
    )

    val webhookRetryCount: StateFlow<Int> = settingsDataStore.webhookRetryCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 3
    )

    val webdavUrl: StateFlow<String> = settingsDataStore.webdavUrl.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ""
    )

    val webdavUsername: StateFlow<String> = settingsDataStore.webdavUsername.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ""
    )

    val webdavPassword: StateFlow<String> = settingsDataStore.webdavPassword.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ""
    )

    val appLanguage: StateFlow<String> = settingsDataStore.appLanguage.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "en"
    )

    val appCurrency: StateFlow<String> = settingsDataStore.appCurrency.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "THB"
    )

    fun updateHost(host: String) {
        viewModelScope.launch {
            settingsDataStore.updateAmqpHost(host)
        }
    }

    fun updatePort(port: Int) {
        viewModelScope.launch {
            settingsDataStore.updateAmqpPort(port)
        }
    }

    fun updateUsername(username: String) {
        viewModelScope.launch {
            settingsDataStore.updateAmqpUsername(username)
        }
    }

    fun updatePassword(password: String) {
        viewModelScope.launch {
            settingsDataStore.updateAmqpPassword(password)
        }
    }

    fun updateVirtualHost(virtualHost: String) {
        viewModelScope.launch {
            settingsDataStore.updateAmqpVirtualHost(virtualHost)
        }
    }

    fun updateExchange(exchange: String) {
        viewModelScope.launch {
            settingsDataStore.updateAmqpExchange(exchange)
        }
    }

    fun updateRoutingKey(routingKey: String) {
        viewModelScope.launch {
            settingsDataStore.updateAmqpRoutingKey(routingKey)
        }
    }

    fun updateUseSsl(useSsl: Boolean) {
        viewModelScope.launch {
            settingsDataStore.updateAmqpUseSsl(useSsl)
        }
    }

    fun updateS3Endpoint(endpoint: String) {
        viewModelScope.launch {
            settingsDataStore.updateS3Endpoint(endpoint)
        }
    }

    fun updateS3Region(region: String) {
        viewModelScope.launch {
            settingsDataStore.updateS3Region(region)
        }
    }

    fun updateS3Bucket(bucket: String) {
        viewModelScope.launch {
            settingsDataStore.updateS3Bucket(bucket)
        }
    }

    fun updateS3AccessKey(accessKey: String) {
        viewModelScope.launch {
            settingsDataStore.updateS3AccessKey(accessKey)
        }
    }

    fun updateS3SecretKey(secretKey: String) {
        viewModelScope.launch {
            settingsDataStore.updateS3SecretKey(secretKey)
        }
    }

    fun updateS3UseSsl(useSsl: Boolean) {
        viewModelScope.launch {
            settingsDataStore.updateS3UseSsl(useSsl)
        }
    }

    fun updateLanguage(language: String) {
        viewModelScope.launch {
            settingsDataStore.updateAppLanguage(language)
        }
    }

    fun updateCurrency(currency: String) {
        viewModelScope.launch {
            settingsDataStore.updateAppCurrency(currency)
        }
    }

    fun updateSyncBackend(backend: String) {
        viewModelScope.launch {
            settingsDataStore.updateSyncBackend(backend)
        }
    }

    fun updateWebhookUrl(url: String) {
        viewModelScope.launch {
            settingsDataStore.updateWebhookUrl(url)
        }
    }

    fun updateWebhookAuthHeader(authHeader: String) {
        viewModelScope.launch {
            settingsDataStore.updateWebhookAuthHeader(authHeader)
        }
    }

    fun updateWebhookRetryCount(retryCount: Int) {
        viewModelScope.launch {
            settingsDataStore.updateWebhookRetryCount(retryCount)
        }
    }

    fun updateWebdavUrl(url: String) {
        viewModelScope.launch {
            settingsDataStore.updateWebdavUrl(url)
        }
    }

    fun updateWebdavUsername(username: String) {
        viewModelScope.launch {
            settingsDataStore.updateWebdavUsername(username)
        }
    }

    fun updateWebdavPassword(password: String) {
        viewModelScope.launch {
            settingsDataStore.updateWebdavPassword(password)
        }
    }
}
