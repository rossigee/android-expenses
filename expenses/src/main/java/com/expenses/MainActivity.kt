package com.expenses

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.MimeTypeMap
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.core.content.IntentCompat
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.expenses.data.local.SettingsDataStore
import com.expenses.data.local.entity.Expense
import com.expenses.presentation.ui.AddExpenseScreen
import com.expenses.presentation.ui.ExpenseDetailScreen
import com.expenses.presentation.ui.ExpenseListScreen
import com.expenses.presentation.ui.QRScannerScreen
import com.expenses.presentation.ui.SettingsScreen
import com.expenses.presentation.viewmodel.ExpenseViewModel
import com.expenses.ui.theme.ExpenseTrackerTheme
import com.expenses.util.LocaleHelper
import com.expenses.util.PhotoMetadata
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import androidx.compose.ui.res.stringResource
import com.expenses.R

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    /** Media shared into the app from another app (gallery share sheet). */
    val sharedMedia = mutableStateOf<Uri?>(null)

    override fun attachBaseContext(newBase: Context) {
        val settingsDataStore = SettingsDataStore(newBase)
        val language = runBlocking {
            settingsDataStore.appLanguage.first()
        }
        val context = LocaleHelper.setLocale(newBase, language)
        super.attachBaseContext(context)
    }

    @androidx.camera.core.ExperimentalGetImage
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleShareIntent(intent)
        setContent {
            ExpenseTrackerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ExpenseTrackerApp()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShareIntent(intent)
    }

    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND) {
            // API 33+ overload guarded for minSdk 26 by the compat helper.
            IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.let {
                sharedMedia.value = it
            }
        }
    }
}

enum class Screen {
    LIST, ADD, DETAIL, SETTINGS, QR_SCANNER
}

@androidx.camera.core.ExperimentalGetImage
@Suppress("DEPRECATION")
@Composable
fun ExpenseTrackerApp(
    viewModel: ExpenseViewModel = hiltViewModel(),
    settingsViewModel: com.expenses.presentation.viewmodel.SettingsViewModel = hiltViewModel(),
    vendorViewModel: com.expenses.presentation.viewmodel.VendorViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val expenses by viewModel.expenses.collectAsState()
    val unsyncedCount by viewModel.unsyncedCount.collectAsState()
    val lastSyncedAt by viewModel.lastSyncedAt.collectAsState()
    val syncState by viewModel.syncState.collectAsState()
    val showSynced by viewModel.showSynced.collectAsState()
    val selectedExpense by viewModel.selectedExpense.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.message) {
        uiState.message?.let { message ->
            snackbarHostState.showSnackbar(if (uiState.isError) "Error: $message" else message)
            viewModel.clearMessage()
        }
    }
    val currentLocation by viewModel.currentLocation.collectAsState()
    val currentPhotoUri by viewModel.currentPhotoUri.collectAsState()
    val receiptAnalysis by viewModel.receiptAnalysis.collectAsState()

    // Refresh the vendor directory from Odoo whenever the app starts.
    LaunchedEffect(Unit) {
        vendorViewModel.syncVendorDirectory()
    }

    // Settings state
    val amqpHost by settingsViewModel.amqpHost.collectAsState()
    val amqpPort by settingsViewModel.amqpPort.collectAsState()
    val amqpUsername by settingsViewModel.amqpUsername.collectAsState()
    val amqpPassword by settingsViewModel.amqpPassword.collectAsState()
    val amqpVirtualHost by settingsViewModel.amqpVirtualHost.collectAsState()
    val amqpExchange by settingsViewModel.amqpExchange.collectAsState()
    val amqpRoutingKey by settingsViewModel.amqpRoutingKey.collectAsState()
    val amqpUseSsl by settingsViewModel.amqpUseSsl.collectAsState()

    // Saved across rotation: the expense form's saveable state hangs off the
    // current screen and the draft key.
    var currentScreen by rememberSaveable { mutableStateOf(Screen.LIST) }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var pendingPhotoFile by remember { mutableStateOf<File?>(null) }
    var photoTakenAt by remember { mutableStateOf<Long?>(null) }
    var draftKey by rememberSaveable { mutableStateOf(0) }
    // The historical entry being duplicated into the add form, if any.
    // remember (not saveable): Expense is not Parcelable, and the form's own
    // fields are saveable, so a rotation keeps what was typed regardless.
    var duplicateSource by remember { mutableStateOf<Expense?>(null) }

    // Camera launcher
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && photoUri != null) {
            viewModel.setPhotoUri(photoUri.toString())
            photoTakenAt = pendingPhotoFile?.lastModified()
        }
    }

    // Helper function to create image file
    val createImageFile: () -> File = {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val imageFileName = "RECEIPT_$timeStamp"
        val storageDir = File(context.filesDir, "receipts")
        if (!storageDir.exists()) {
            storageDir.mkdirs()
        }
        File.createTempFile(imageFileName, ".jpg", storageDir)
    }

    // Function to launch camera
    val launchCamera: () -> Unit = {
        val imageFile = createImageFile()
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            imageFile
        )
        photoUri = uri
        pendingPhotoFile = imageFile
        cameraLauncher.launch(uri)
    }

    // Copy media shared or picked from another app into app storage
    val persistMedia: (Uri) -> String? = { uri ->
        try {
            val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "bin"
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val storageDir = File(context.filesDir, "receipts")
            if (!storageDir.exists()) storageDir.mkdirs()
            val file = File(storageDir, "SHARED_$timeStamp.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { input.copyTo(it) }
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file).toString()
        } catch (e: Exception) {
            android.util.Log.w("MainActivity", "Could not persist shared media", e)
            null
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            photoTakenAt = PhotoMetadata.takenAt(context, it)
            persistMedia(it)?.let { saved ->
                photoUri = Uri.parse(saved)
                viewModel.setPhotoUri(saved)
            }
        }
    }

    // Media shared into the app from another app starts a fresh draft.
    val shared = (context as? MainActivity)?.sharedMedia?.value
    LaunchedEffect(shared) {
        if (shared != null) {
            photoTakenAt = PhotoMetadata.takenAt(context, shared)
            persistMedia(shared)?.let { saved ->
                photoUri = Uri.parse(saved)
                viewModel.setPhotoUri(saved)
            }
            draftKey++
            currentScreen = Screen.ADD
            (context as? MainActivity)?.sharedMedia?.value = null
        }
    }

    // Location permission launcher
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.captureCurrentLocation()
        }
    }

    // Camera permission launcher
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            launchCamera()
        }
    }

    // Every screen brings its own Scaffold and TopAppBar, which already apply
    // the system bar insets. Consuming them here as well padded the app bar by
    // a second status bar's height. The snackbar keeps its own bottom inset.
    Scaffold(
        snackbarHost = {
            SnackbarHost(
                snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
    Box(modifier = Modifier.padding(innerPadding)) {
    when (currentScreen) {
        Screen.LIST -> {
            ExpenseListScreen(
                expenses = expenses,
                unsyncedCount = unsyncedCount,
                lastSyncedAt = lastSyncedAt,
                showSynced = showSynced,
                syncState = syncState,
                onAddExpense = {
                    duplicateSource = null
                    currentScreen = Screen.ADD
                },
                onExpenseClick = { expense ->
                    viewModel.selectExpense(expense)
                    currentScreen = Screen.DETAIL
                },
                onDeleteExpense = { expense ->
                    viewModel.deleteExpense(expense)
                },
                onOpenSettings = { currentScreen = Screen.SETTINGS },
                onSyncNow = { viewModel.syncNow() },
                onToggleShowSynced = { viewModel.toggleShowSynced() }
            )
        }

        Screen.ADD -> {
            key(draftKey) {
                AddExpenseScreen(
                    onAddExpense = { amount, paymentMethod, category, merchant, description, location, photoUriString, timestamp ->
                        viewModel.addExpense(
                            amount = amount,
                            paymentMethod = paymentMethod,
                            category = category,
                            merchant = merchant,
                            description = description,
                            location = location,
                            photoUri = photoUriString,
                            timestamp = timestamp
                        )
                    },
                    onNavigateBack = {
                        viewModel.setPhotoUri(null)
                        photoUri = null
                        photoTakenAt = null
                        duplicateSource = null
                        currentScreen = Screen.LIST
                    },
                    onCaptureLocation = {
                        if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
                            android.content.pm.PackageManager.PERMISSION_GRANTED
                        ) {
                            viewModel.captureCurrentLocation()
                        } else {
                            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                        }
                    },
                    onCapturePhoto = {
                        // Check if camera permission is already granted
                        if (context.checkSelfPermission(Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                            launchCamera()
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    onPickPhoto = {
                        galleryLauncher.launch("image/*")
                    },
                    onLookupVendorHistory = { name -> viewModel.lastExpenseForVendor(name) },
                    currentLocation = currentLocation,
                    currentPhotoUri = currentPhotoUri,
                    photoTakenAt = photoTakenAt,
                    receiptAnalysis = receiptAnalysis,
                    initialExpense = duplicateSource
                )
            }
        }

        Screen.DETAIL -> {
            selectedExpense?.let { expense ->
                ExpenseDetailScreen(
                    expense = expense,
                    onUpdateExpense = { updatedExpense ->
                        viewModel.updateExpense(updatedExpense)
                    },
                    onDuplicate = { source ->
                        // A fresh draft key rebuilds the form's saveable state,
                        // and the photo belongs to the original entry.
                        viewModel.setPhotoUri(null)
                        photoUri = null
                        photoTakenAt = null
                        duplicateSource = source
                        draftKey++
                        currentScreen = Screen.ADD
                    },
                    onNavigateBack = {
                        viewModel.clearSelection()
                        currentScreen = Screen.LIST
                    },
                    onCaptureLocation = {
                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    },
                    currentLocation = currentLocation,
                    onQueueImageForUpload = { expenseId, photoPath ->
                        viewModel.queueImageForUpload(expenseId, photoPath)
                    }
                )
            }
        }

        Screen.SETTINGS -> {
            val s3Endpoint by settingsViewModel.s3Endpoint.collectAsState()
            val s3Region by settingsViewModel.s3Region.collectAsState()
            val s3Bucket by settingsViewModel.s3Bucket.collectAsState()
            val s3AccessKey by settingsViewModel.s3AccessKey.collectAsState()
            val s3SecretKey by settingsViewModel.s3SecretKey.collectAsState()
            val s3UseSsl by settingsViewModel.s3UseSsl.collectAsState()
            val syncBackend by settingsViewModel.syncBackend.collectAsState()
            val webhookUrl by settingsViewModel.webhookUrl.collectAsState()
            val webhookAuthHeader by settingsViewModel.webhookAuthHeader.collectAsState()
            val webhookRetryCount by settingsViewModel.webhookRetryCount.collectAsState()
            val webdavUrl by settingsViewModel.webdavUrl.collectAsState()
            val webdavUsername by settingsViewModel.webdavUsername.collectAsState()
            val webdavPassword by settingsViewModel.webdavPassword.collectAsState()
            val appLanguage by settingsViewModel.appLanguage.collectAsState()
            val appCurrency by settingsViewModel.appCurrency.collectAsState()

            SettingsScreen(
                syncBackend = syncBackend,
                amqpHost = amqpHost,
                amqpPort = amqpPort,
                amqpUsername = amqpUsername,
                amqpPassword = amqpPassword,
                amqpVirtualHost = amqpVirtualHost,
                amqpExchange = amqpExchange,
                amqpRoutingKey = amqpRoutingKey,
                amqpUseSsl = amqpUseSsl,
                s3Endpoint = s3Endpoint,
                s3Region = s3Region,
                s3Bucket = s3Bucket,
                s3AccessKey = s3AccessKey,
                s3SecretKey = s3SecretKey,
                s3UseSsl = s3UseSsl,
                webhookUrl = webhookUrl,
                webhookAuthHeader = webhookAuthHeader,
                webhookRetryCount = webhookRetryCount,
                webdavUrl = webdavUrl,
                webdavUsername = webdavUsername,
                webdavPassword = webdavPassword,
                appLanguage = appLanguage,
                appCurrency = appCurrency,
                onUpdateSyncBackend = { settingsViewModel.updateSyncBackend(it) },
                onUpdateHost = { settingsViewModel.updateHost(it) },
                onUpdatePort = { settingsViewModel.updatePort(it) },
                onUpdateUsername = { settingsViewModel.updateUsername(it) },
                onUpdatePassword = { settingsViewModel.updatePassword(it) },
                onUpdateVirtualHost = { settingsViewModel.updateVirtualHost(it) },
                onUpdateExchange = { settingsViewModel.updateExchange(it) },
                onUpdateRoutingKey = { settingsViewModel.updateRoutingKey(it) },
                onUpdateUseSsl = { settingsViewModel.updateUseSsl(it) },
                onUpdateS3Endpoint = { settingsViewModel.updateS3Endpoint(it) },
                onUpdateS3Region = { settingsViewModel.updateS3Region(it) },
                onUpdateS3Bucket = { settingsViewModel.updateS3Bucket(it) },
                onUpdateS3AccessKey = { settingsViewModel.updateS3AccessKey(it) },
                onUpdateS3SecretKey = { settingsViewModel.updateS3SecretKey(it) },
                onUpdateS3UseSsl = { settingsViewModel.updateS3UseSsl(it) },
                onUpdateWebhookUrl = { settingsViewModel.updateWebhookUrl(it) },
                onUpdateWebhookAuthHeader = { settingsViewModel.updateWebhookAuthHeader(it) },
                onUpdateWebhookRetryCount = { settingsViewModel.updateWebhookRetryCount(it) },
                onUpdateWebdavUrl = { settingsViewModel.updateWebdavUrl(it) },
                onUpdateWebdavUsername = { settingsViewModel.updateWebdavUsername(it) },
                onUpdateWebdavPassword = { settingsViewModel.updateWebdavPassword(it) },
                onUpdateLanguage = { settingsViewModel.updateLanguage(it) },
                onUpdateCurrency = { settingsViewModel.updateCurrency(it) },
                onNavigateBack = { currentScreen = Screen.LIST },
                onNavigateToQrScanner = { currentScreen = Screen.QR_SCANNER },
                onRecreateActivity = {
                    (context as? ComponentActivity)?.recreate()
                }
            )
        }

        Screen.QR_SCANNER -> {
            QRScannerScreen(
                onBackClick = { currentScreen = Screen.SETTINGS }
            )
        }
    }

    }
    }
}
