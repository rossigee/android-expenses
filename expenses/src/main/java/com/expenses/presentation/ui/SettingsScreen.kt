package com.expenses.presentation.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.expenses.R

enum class SettingsTab {
    GENERAL, CONFIGURATION, LANGUAGE
}

enum class GeneralSettingsSection {
    PAYMENT_METHODS, CATEGORIES, SYNC_BACKEND, MESSAGE_QUEUE, OBJECT_STORAGE, WEBHOOK, WEBDAV
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    syncBackend: String,
    amqpHost: String,
    amqpPort: Int,
    amqpUsername: String,
    amqpPassword: String,
    amqpVirtualHost: String,
    amqpExchange: String,
    amqpRoutingKey: String,
    amqpUseSsl: Boolean,
    s3Endpoint: String,
    s3Region: String,
    s3Bucket: String,
    s3AccessKey: String,
    s3SecretKey: String,
    s3UseSsl: Boolean,
    webhookUrl: String,
    webhookAuthHeader: String,
    webhookRetryCount: Int,
    webdavUrl: String,
    webdavUsername: String,
    webdavPassword: String,
    appLanguage: String,
    appCurrency: String,
    onUpdateSyncBackend: (String) -> Unit,
    onUpdateHost: (String) -> Unit,
    onUpdatePort: (Int) -> Unit,
    onUpdateUsername: (String) -> Unit,
    onUpdatePassword: (String) -> Unit,
    onUpdateVirtualHost: (String) -> Unit,
    onUpdateExchange: (String) -> Unit,
    onUpdateRoutingKey: (String) -> Unit,
    onUpdateUseSsl: (Boolean) -> Unit,
    onUpdateS3Endpoint: (String) -> Unit,
    onUpdateS3Region: (String) -> Unit,
    onUpdateS3Bucket: (String) -> Unit,
    onUpdateS3AccessKey: (String) -> Unit,
    onUpdateS3SecretKey: (String) -> Unit,
    onUpdateS3UseSsl: (Boolean) -> Unit,
    onUpdateWebhookUrl: (String) -> Unit,
    onUpdateWebhookAuthHeader: (String) -> Unit,
    onUpdateWebhookRetryCount: (Int) -> Unit,
    onUpdateWebdavUrl: (String) -> Unit,
    onUpdateWebdavUsername: (String) -> Unit,
    onUpdateWebdavPassword: (String) -> Unit,
    onUpdateLanguage: (String) -> Unit,
    onUpdateCurrency: (String) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToQrScanner: () -> Unit,
    onRecreateActivity: () -> Unit
) {
    var selectedSyncBackend by remember(syncBackend) { mutableStateOf(syncBackend) }
    var host by remember(amqpHost) { mutableStateOf(amqpHost) }
    var port by remember(amqpPort) { mutableStateOf(amqpPort.toString()) }
    var username by remember(amqpUsername) { mutableStateOf(amqpUsername) }
    var password by remember(amqpPassword) { mutableStateOf(amqpPassword) }
    var virtualHost by remember(amqpVirtualHost) { mutableStateOf(amqpVirtualHost) }
    var exchange by remember(amqpExchange) { mutableStateOf(amqpExchange) }
    var routingKey by remember(amqpRoutingKey) { mutableStateOf(amqpRoutingKey) }
    var useSsl by remember(amqpUseSsl) { mutableStateOf(amqpUseSsl) }

    var endpoint by remember(s3Endpoint) { mutableStateOf(s3Endpoint) }
    var region by remember(s3Region) { mutableStateOf(s3Region) }
    var bucket by remember(s3Bucket) { mutableStateOf(s3Bucket) }
    var accessKey by remember(s3AccessKey) { mutableStateOf(s3AccessKey) }
    var secretKey by remember(s3SecretKey) { mutableStateOf(s3SecretKey) }
    var s3Ssl by remember(s3UseSsl) { mutableStateOf(s3UseSsl) }

    var webhookUrl by remember(webhookUrl) { mutableStateOf(webhookUrl) }
    var webhookAuthHeader by remember(webhookAuthHeader) { mutableStateOf(webhookAuthHeader) }
    var webhookRetry by remember(webhookRetryCount) { mutableStateOf(webhookRetryCount.toString()) }
    var webdavUrl by remember(webdavUrl) { mutableStateOf(webdavUrl) }
    var webdavUsername by remember(webdavUsername) { mutableStateOf(webdavUsername) }
    var webdavPassword by remember(webdavPassword) { mutableStateOf(webdavPassword) }

    var selectedTab by remember { mutableStateOf(SettingsTab.GENERAL) }
    var expandedSection by remember { mutableStateOf<GeneralSettingsSection?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab.ordinal) {
                Tab(
                    selected = selectedTab == SettingsTab.GENERAL,
                    onClick = { selectedTab = SettingsTab.GENERAL },
                    text = { Text(stringResource(R.string.general)) }
                )
                Tab(
                    selected = selectedTab == SettingsTab.CONFIGURATION,
                    onClick = { selectedTab = SettingsTab.CONFIGURATION },
                    text = { Text(stringResource(R.string.config)) }
                )
                Tab(
                    selected = selectedTab == SettingsTab.LANGUAGE,
                    onClick = { selectedTab = SettingsTab.LANGUAGE },
                    text = { Text(stringResource(R.string.language)) }
                )
            }

            when (selectedTab) {
                SettingsTab.GENERAL -> GeneralSettings(
                    expandedSection = expandedSection,
                    onSectionChange = { expandedSection = it },
                    selectedSyncBackend = selectedSyncBackend,
                    host = host,
                    port = port,
                    username = username,
                    password = password,
                    virtualHost = virtualHost,
                    exchange = exchange,
                    routingKey = routingKey,
                    useSsl = useSsl,
                    endpoint = endpoint,
                    region = region,
                    bucket = bucket,
                    accessKey = accessKey,
                    secretKey = secretKey,
                    s3Ssl = s3Ssl,
                    webhookUrl = webhookUrl,
                    webhookAuthHeader = webhookAuthHeader,
                    webhookRetry = webhookRetry,
                    webdavUrl = webdavUrl,
                    webdavUsername = webdavUsername,
                    webdavPassword = webdavPassword,
                    onSyncBackendChange = { selectedSyncBackend = it },
                    onHostChange = { host = it },
                    onPortChange = { port = it },
                    onUsernameChange = { username = it },
                    onPasswordChange = { password = it },
                    onVirtualHostChange = { virtualHost = it },
                    onExchangeChange = { exchange = it },
                    onRoutingKeyChange = { routingKey = it },
                    onUseSslChange = { useSsl = it },
                    onEndpointChange = { endpoint = it },
                    onRegionChange = { region = it },
                    onBucketChange = { bucket = it },
                    onAccessKeyChange = { accessKey = it },
                    onSecretKeyChange = { secretKey = it },
                    onS3SslChange = { s3Ssl = it },
                    onWebhookUrlChange = { webhookUrl = it },
                    onWebhookAuthHeaderChange = { webhookAuthHeader = it },
                    onWebhookRetryChange = { webhookRetry = it },
                    onWebdavUrlChange = { webdavUrl = it },
                    onWebdavUsernameChange = { webdavUsername = it },
                    onWebdavPasswordChange = { webdavPassword = it },
                    onSaveSyncBackend = { onUpdateSyncBackend(selectedSyncBackend) },
                    onSaveAmqp = {
                        onUpdateHost(host)
                        port.toIntOrNull()?.let { onUpdatePort(it) }
                        onUpdateUsername(username)
                        onUpdatePassword(password)
                        onUpdateVirtualHost(virtualHost)
                        onUpdateExchange(exchange)
                        onUpdateRoutingKey(routingKey)
                        onUpdateUseSsl(useSsl)
                    },
                    onSaveS3 = {
                        onUpdateS3Endpoint(endpoint)
                        onUpdateS3Region(region)
                        onUpdateS3Bucket(bucket)
                        onUpdateS3AccessKey(accessKey)
                        onUpdateS3SecretKey(secretKey)
                        onUpdateS3UseSsl(s3Ssl)
                    },
                    onSaveWebhook = {
                        onUpdateWebhookUrl(webhookUrl)
                        onUpdateWebhookAuthHeader(webhookAuthHeader)
                        webhookRetry.toIntOrNull()?.let { onUpdateWebhookRetryCount(it) }
                    },
                    onSaveWebdav = {
                        onUpdateWebdavUrl(webdavUrl)
                        onUpdateWebdavUsername(webdavUsername)
                        onUpdateWebdavPassword(webdavPassword)
                    }
                )

                SettingsTab.CONFIGURATION -> ConfigManagementScreen(
                    onScanQrClick = onNavigateToQrScanner
                )

                SettingsTab.LANGUAGE -> LanguageSettings(
                    currentLanguage = appLanguage,
                    currentCurrency = appCurrency,
                    onLanguageChange = { language ->
                        onUpdateLanguage(language)
                        onRecreateActivity()
                    },
                    onCurrencyChange = onUpdateCurrency
                )
            }
        }
    }
}

@Composable
fun GeneralSettings(
    expandedSection: GeneralSettingsSection?,
    onSectionChange: (GeneralSettingsSection?) -> Unit,
    selectedSyncBackend: String,
    host: String,
    port: String,
    username: String,
    password: String,
    virtualHost: String,
    exchange: String,
    routingKey: String,
    useSsl: Boolean,
    endpoint: String,
    region: String,
    bucket: String,
    accessKey: String,
    secretKey: String,
    s3Ssl: Boolean,
    webhookUrl: String,
    webhookAuthHeader: String,
    webhookRetry: String,
    webdavUrl: String,
    webdavUsername: String,
    webdavPassword: String,
    onSyncBackendChange: (String) -> Unit,
    onHostChange: (String) -> Unit,
    onPortChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onVirtualHostChange: (String) -> Unit,
    onExchangeChange: (String) -> Unit,
    onRoutingKeyChange: (String) -> Unit,
    onUseSslChange: (Boolean) -> Unit,
    onEndpointChange: (String) -> Unit,
    onRegionChange: (String) -> Unit,
    onBucketChange: (String) -> Unit,
    onAccessKeyChange: (String) -> Unit,
    onSecretKeyChange: (String) -> Unit,
    onS3SslChange: (Boolean) -> Unit,
    onWebhookUrlChange: (String) -> Unit,
    onWebhookAuthHeaderChange: (String) -> Unit,
    onWebhookRetryChange: (String) -> Unit,
    onWebdavUrlChange: (String) -> Unit,
    onWebdavUsernameChange: (String) -> Unit,
    onWebdavPasswordChange: (String) -> Unit,
    onSaveSyncBackend: () -> Unit,
    onSaveAmqp: () -> Unit,
    onSaveS3: () -> Unit,
    onSaveWebhook: () -> Unit,
    onSaveWebdav: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // Payment Methods Section
        ExpandableSection(
            title = stringResource(R.string.payment_methods),
            isExpanded = expandedSection == GeneralSettingsSection.PAYMENT_METHODS,
            onToggle = {
                onSectionChange(
                    if (expandedSection == GeneralSettingsSection.PAYMENT_METHODS) null
                    else GeneralSettingsSection.PAYMENT_METHODS
                )
            }
        ) {
            PaymentMethodsSettings()
        }

        HorizontalDivider()

        // Categories Section
        ExpandableSection(
            title = stringResource(R.string.categories),
            isExpanded = expandedSection == GeneralSettingsSection.CATEGORIES,
            onToggle = {
                onSectionChange(
                    if (expandedSection == GeneralSettingsSection.CATEGORIES) null
                    else GeneralSettingsSection.CATEGORIES
                )
            }
        ) {
            CategoriesSettings()
        }

        HorizontalDivider()

        // Sync Backend Section
        ExpandableSection(
            title = stringResource(R.string.sync_backend),
            isExpanded = expandedSection == GeneralSettingsSection.SYNC_BACKEND,
            onToggle = {
                onSectionChange(
                    if (expandedSection == GeneralSettingsSection.SYNC_BACKEND) null
                    else GeneralSettingsSection.SYNC_BACKEND
                )
            }
        ) {
            SyncBackendSettings(
                selectedBackend = selectedSyncBackend,
                onBackendChange = onSyncBackendChange,
                onSave = onSaveSyncBackend
            )
        }

        if (selectedSyncBackend == "amqp") {
            HorizontalDivider()

            // AMQP Section
            ExpandableSection(
                title = stringResource(R.string.message_queue_title),
                isExpanded = expandedSection == GeneralSettingsSection.MESSAGE_QUEUE,
                onToggle = {
                    onSectionChange(
                        if (expandedSection == GeneralSettingsSection.MESSAGE_QUEUE) null
                        else GeneralSettingsSection.MESSAGE_QUEUE
                    )
                }
            ) {
                MessageQueueSettings(
                    host = host,
                    port = port,
                    username = username,
                    password = password,
                    virtualHost = virtualHost,
                    exchange = exchange,
                    routingKey = routingKey,
                    useSsl = useSsl,
                    onHostChange = onHostChange,
                    onPortChange = onPortChange,
                    onUsernameChange = onUsernameChange,
                    onPasswordChange = onPasswordChange,
                    onVirtualHostChange = onVirtualHostChange,
                    onExchangeChange = onExchangeChange,
                    onRoutingKeyChange = onRoutingKeyChange,
                    onUseSslChange = onUseSslChange,
                    onSave = onSaveAmqp
                )
            }

            HorizontalDivider()

            // MinIO Section
            ExpandableSection(
                title = stringResource(R.string.object_storage_title),
                isExpanded = expandedSection == GeneralSettingsSection.OBJECT_STORAGE,
                onToggle = {
                    onSectionChange(
                        if (expandedSection == GeneralSettingsSection.OBJECT_STORAGE) null
                        else GeneralSettingsSection.OBJECT_STORAGE
                    )
                }
            ) {
                ObjectStorageSettings(
                endpoint = endpoint,
                region = region,
                bucket = bucket,
                accessKey = accessKey,
                secretKey = secretKey,
                useSsl = s3Ssl,
                onEndpointChange = onEndpointChange,
                onRegionChange = onRegionChange,
                onBucketChange = onBucketChange,
                onAccessKeyChange = onAccessKeyChange,
                onSecretKeyChange = onSecretKeyChange,
                onUseSslChange = onS3SslChange,
                onSave = onSaveS3
            )
            }
        } else {
            HorizontalDivider()

            // Webhook Section
            ExpandableSection(
                title = stringResource(R.string.webhook_title),
                isExpanded = expandedSection == GeneralSettingsSection.WEBHOOK,
                onToggle = {
                    onSectionChange(
                        if (expandedSection == GeneralSettingsSection.WEBHOOK) null
                        else GeneralSettingsSection.WEBHOOK
                    )
                }
            ) {
                WebhookSettings(
                    url = webhookUrl,
                    authHeader = webhookAuthHeader,
                    retryCount = webhookRetry,
                    onUrlChange = onWebhookUrlChange,
                    onAuthHeaderChange = onWebhookAuthHeaderChange,
                    onRetryCountChange = onWebhookRetryChange,
                    onSave = onSaveWebhook
                )
            }

            HorizontalDivider()

            // WebDAV Section
            ExpandableSection(
                title = stringResource(R.string.webdav_title),
                isExpanded = expandedSection == GeneralSettingsSection.WEBDAV,
                onToggle = {
                    onSectionChange(
                        if (expandedSection == GeneralSettingsSection.WEBDAV) null
                        else GeneralSettingsSection.WEBDAV
                    )
                }
            ) {
                WebDAVSettings(
                    url = webdavUrl,
                    username = webdavUsername,
                    password = webdavPassword,
                    onUrlChange = onWebdavUrlChange,
                    onUsernameChange = onWebdavUsernameChange,
                    onPasswordChange = onWebdavPasswordChange,
                    onSave = onSaveWebdav
                )
            }
        }
    }
}

@Composable
fun ExpandableSection(
    title: String,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    Column {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = if (isExpanded) {
                        Icons.Default.ExpandLess
                    } else {
                        Icons.Default.ExpandMore
                    },
                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (isExpanded) {
            content()
        }
    }
}

@Composable
fun LanguageSettings(
    currentLanguage: String,
    currentCurrency: String,
    onLanguageChange: (String) -> Unit,
    onCurrencyChange: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Language Section
        Text(
            stringResource(R.string.language),
            style = MaterialTheme.typography.titleLarge
        )

        Text(
            stringResource(R.string.select_language),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onLanguageChange("en") }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.english),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    RadioButton(
                        selected = currentLanguage == "en",
                        onClick = { onLanguageChange("en") }
                    )
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onLanguageChange("th") }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.thai),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    RadioButton(
                        selected = currentLanguage == "th",
                        onClick = { onLanguageChange("th") }
                    )
                }
            }
        }

        // Currency Section
        Spacer(modifier = Modifier.height(8.dp))

        Text(
            stringResource(R.string.currency),
            style = MaterialTheme.typography.titleLarge
        )

        Text(
            stringResource(R.string.select_currency),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        CurrencySelectionCard(
            currentCurrency = currentCurrency,
            onCurrencyChange = onCurrencyChange
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    stringResource(R.string.note),
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    stringResource(R.string.minio_info),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
fun CurrencySelectionCard(
    currentCurrency: String,
    onCurrencyChange: (String) -> Unit
) {
    val currencies = remember {
        listOf(
            "THB" to "Thai Baht (฿)",
            "USD" to "US Dollar ($)",
            "EUR" to "Euro (€)",
            "GBP" to "British Pound (£)",
            "JPY" to "Japanese Yen (¥)",
            "CNY" to "Chinese Yuan (¥)",
            "AUD" to "Australian Dollar (A$)",
            "CAD" to "Canadian Dollar (C$)",
            "SGD" to "Singapore Dollar (S$)",
            "HKD" to "Hong Kong Dollar (HK$)",
            "INR" to "Indian Rupee (₹)",
            "KRW" to "South Korean Won (₩)",
            "MYR" to "Malaysian Ringgit (RM)",
            "PHP" to "Philippine Peso (₱)",
            "VND" to "Vietnamese Dong (₫)"
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            currencies.forEachIndexed { index, (code, name) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCurrencyChange(code) }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        name,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    RadioButton(
                        selected = currentCurrency == code,
                        onClick = { onCurrencyChange(code) }
                    )
                }

                if (index < currencies.size - 1) {
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
fun MessageQueueSettings(
    host: String,
    port: String,
    username: String,
    password: String,
    virtualHost: String,
    exchange: String,
    routingKey: String,
    useSsl: Boolean,
    onHostChange: (String) -> Unit,
    onPortChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onVirtualHostChange: (String) -> Unit,
    onExchangeChange: (String) -> Unit,
    onRoutingKeyChange: (String) -> Unit,
    onUseSslChange: (Boolean) -> Unit,
    onSave: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            stringResource(R.string.rabbitmq_config),
            style = MaterialTheme.typography.titleLarge
        )

        Text(
            stringResource(R.string.rabbitmq_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Host
        OutlinedTextField(
            value = host,
            onValueChange = onHostChange,
            label = { Text(stringResource(R.string.host)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text(stringResource(R.string.host_placeholder)) }
        )

        // Port
        OutlinedTextField(
            value = port,
            onValueChange = onPortChange,
            label = { Text(stringResource(R.string.port)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            placeholder = { Text(stringResource(R.string.port_default)) }
        )

        // Username
        OutlinedTextField(
            value = username,
            onValueChange = onUsernameChange,
            label = { Text(stringResource(R.string.username)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        // Password
        OutlinedTextField(
            value = password,
            onValueChange = onPasswordChange,
            label = { Text(stringResource(R.string.password)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )

        // Virtual Host
        OutlinedTextField(
            value = virtualHost,
            onValueChange = onVirtualHostChange,
            label = { Text(stringResource(R.string.virtual_host)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text(stringResource(R.string.virtual_host_default)) }
        )

        // Exchange
        OutlinedTextField(
            value = exchange,
            onValueChange = onExchangeChange,
            label = { Text(stringResource(R.string.exchange)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text(stringResource(R.string.exchange_placeholder)) }
        )

        // Routing Key
        OutlinedTextField(
            value = routingKey,
            onValueChange = onRoutingKeyChange,
            label = { Text(stringResource(R.string.routing_key)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text(stringResource(R.string.routing_key_placeholder)) }
        )

        // SSL Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                stringResource(R.string.use_ssl_tls),
                style = MaterialTheme.typography.bodyLarge
            )
            Switch(
                checked = useSsl,
                onCheckedChange = onUseSslChange
            )
        }

        HorizontalDivider()

        // Save Button
        Button(
            onClick = onSave,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.save_settings))
        }

        // Info card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    stringResource(R.string.important),
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    stringResource(R.string.rabbitmq_info),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
fun ObjectStorageSettings(
    endpoint: String,
    region: String,
    bucket: String,
    accessKey: String,
    secretKey: String,
    useSsl: Boolean,
    onEndpointChange: (String) -> Unit,
    onRegionChange: (String) -> Unit,
    onBucketChange: (String) -> Unit,
    onAccessKeyChange: (String) -> Unit,
    onSecretKeyChange: (String) -> Unit,
    onUseSslChange: (Boolean) -> Unit,
    onSave: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            stringResource(R.string.minio_config),
            style = MaterialTheme.typography.titleLarge
        )

        Text(
            stringResource(R.string.minio_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Endpoint
        OutlinedTextField(
            value = endpoint,
            onValueChange = onEndpointChange,
            label = { Text(stringResource(R.string.endpoint)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text(stringResource(R.string.endpoint_placeholder)) }
        )

        // Region
        OutlinedTextField(
            value = region,
            onValueChange = onRegionChange,
            label = { Text(stringResource(R.string.region)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text(stringResource(R.string.region_default)) }
        )

        // Bucket
        OutlinedTextField(
            value = bucket,
            onValueChange = onBucketChange,
            label = { Text(stringResource(R.string.bucket)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text(stringResource(R.string.bucket_placeholder)) }
        )

        // Access Key
        OutlinedTextField(
            value = accessKey,
            onValueChange = onAccessKeyChange,
            label = { Text(stringResource(R.string.access_key)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        // Secret Key
        OutlinedTextField(
            value = secretKey,
            onValueChange = onSecretKeyChange,
            label = { Text(stringResource(R.string.secret_key)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )

        // SSL Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                stringResource(R.string.use_ssl_tls),
                style = MaterialTheme.typography.bodyLarge
            )
            Switch(
                checked = useSsl,
                onCheckedChange = onUseSslChange
            )
        }

        HorizontalDivider()

        // Save Button
        Button(
            onClick = onSave,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.save_settings))
        }

        // Info card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    stringResource(R.string.note),
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    stringResource(R.string.minio_info),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
fun SyncBackendSettings(
    selectedBackend: String,
    onBackendChange: (String) -> Unit,
    onSave: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            stringResource(R.string.sync_backend_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onBackendChange("amqp") }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.amqp_backend),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            stringResource(R.string.amqp_backend_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    RadioButton(
                        selected = selectedBackend == "amqp",
                        onClick = { onBackendChange("amqp") }
                    )
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onBackendChange("webhook") }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.webhook_backend),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            stringResource(R.string.webhook_backend_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    RadioButton(
                        selected = selectedBackend == "webhook",
                        onClick = { onBackendChange("webhook") }
                    )
                }
            }
        }

        Button(
            onClick = onSave,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.save_settings))
        }
    }
}

@Composable
fun WebhookSettings(
    url: String,
    authHeader: String,
    retryCount: String,
    onUrlChange: (String) -> Unit,
    onAuthHeaderChange: (String) -> Unit,
    onRetryCountChange: (String) -> Unit,
    onSave: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            stringResource(R.string.webhook_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = url,
            onValueChange = onUrlChange,
            label = { Text(stringResource(R.string.webhook_url)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text(stringResource(R.string.webhook_url_placeholder)) }
        )

        OutlinedTextField(
            value = authHeader,
            onValueChange = onAuthHeaderChange,
            label = { Text(stringResource(R.string.webhook_auth_header)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            placeholder = { Text(stringResource(R.string.webhook_auth_placeholder)) }
        )

        OutlinedTextField(
            value = retryCount,
            onValueChange = onRetryCountChange,
            label = { Text(stringResource(R.string.retry_count)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )

        Button(
            onClick = onSave,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.save_settings))
        }
    }
}

@Composable
fun WebDAVSettings(
    url: String,
    username: String,
    password: String,
    onUrlChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSave: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            stringResource(R.string.webdav_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = url,
            onValueChange = onUrlChange,
            label = { Text(stringResource(R.string.webdav_url)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text(stringResource(R.string.webdav_url_placeholder)) }
        )

        OutlinedTextField(
            value = username,
            onValueChange = onUsernameChange,
            label = { Text(stringResource(R.string.username)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = password,
            onValueChange = onPasswordChange,
            label = { Text(stringResource(R.string.password)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )

        Button(
            onClick = onSave,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.save_settings))
        }
    }
}
