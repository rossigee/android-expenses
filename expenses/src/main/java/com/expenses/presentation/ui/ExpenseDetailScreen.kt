package com.expenses.presentation.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil.compose.AsyncImage
import com.expenses.data.local.entity.Expense
import com.expenses.presentation.viewmodel.CategoryViewModel
import com.expenses.presentation.viewmodel.PaymentMethodViewModel
import com.expenses.presentation.viewmodel.VendorViewModel
import com.expenses.util.CurrencyHelper
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.ui.res.stringResource
import com.expenses.R

@Suppress("DEPRECATION")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseDetailScreen(
    expense: Expense,
    onUpdateExpense: (Expense) -> Unit,
    // Opens the add form pre-filled from this entry, timestamped now.
    onDuplicate: (Expense) -> Unit,
    onNavigateBack: () -> Unit,
    onCaptureLocation: () -> Unit,
    currentLocation: Pair<Double, Double>?,
    onQueueImageForUpload: (String, String) -> Unit,
    paymentMethodViewModel: PaymentMethodViewModel = hiltViewModel(),
    categoryViewModel: CategoryViewModel = hiltViewModel(),
    vendorViewModel: VendorViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val paymentMethods by paymentMethodViewModel.paymentMethods.collectAsState()
    val categories by categoryViewModel.categories.collectAsState()
    val commonVendors by vendorViewModel.commonVendors.collectAsState()

    // Track which field is being edited
    var editingField by remember { mutableStateOf<String?>(null) }

    // Editable fields
    var amount by remember { mutableStateOf(expense.amount.toString()) }
    var currency by remember { mutableStateOf(expense.currency) }
    var paymentMethod by remember { mutableStateOf(expense.paymentMethod) }
    var category by remember { mutableStateOf(expense.category ?: "") }
    var merchant by remember { mutableStateOf(expense.merchant ?: "") }
    var description by remember { mutableStateOf(expense.description ?: "") }
    var photoUri by remember { mutableStateOf(expense.receiptPhotoPath?.let { Uri.parse(it) }) }

    var showPaymentMethodMenu by remember { mutableStateOf(false) }
    var showCategoryMenu by remember { mutableStateOf(false) }
    var showPhotoOptions by remember { mutableStateOf(false) }
    var showPhotoDialog by remember { mutableStateOf(false) }
    var imageKey by remember { mutableStateOf(0) }
    var vendorExpanded by remember { mutableStateOf(false) }

    // Filter vendors based on input
    val filteredVendors = remember(merchant, commonVendors) {
        if (merchant.isBlank()) {
            commonVendors
        } else {
            commonVendors.filter { it.contains(merchant, ignoreCase = true) }
        }
    }

    // Track if any changes have been made
    var hasChanges by remember { mutableStateOf(false) }

    // Auto-save changes when fields change
    fun saveChanges() {
        val photoPath = photoUri?.toString()

        // Save vendor to common vendors if it's new and not blank
        if (merchant.isNotBlank()) {
            vendorViewModel.addVendor(merchant)
        }

        // Queue image for upload if photo exists and changed
        if (photoPath != null && photoPath != expense.receiptPhotoPath) {
            onQueueImageForUpload(expense.id, photoPath)
        }

        val updatedExpense = expense.copy(
            amount = amount.toDoubleOrNull() ?: expense.amount,
            currency = currency,
            paymentMethod = paymentMethod,
            category = category.ifBlank { null },
            merchant = merchant.ifBlank { null },
            description = description.ifBlank { null },
            receiptPhotoPath = photoPath,
            latitude = currentLocation?.first ?: expense.latitude,
            longitude = currentLocation?.second ?: expense.longitude,
            isSynced = false
        )
        onUpdateExpense(updatedExpense)
        hasChanges = false
    }

    // Camera launcher
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            // Photo saved to photoUri - increment key to force image reload
            imageKey++
            hasChanges = true
            saveChanges()
        }
    }

    // Gallery picker launcher
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            // Copy to internal storage
            val photoFile = File(context.filesDir, "receipt_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                photoFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            val internalUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                photoFile
            )
            photoUri = internalUri
            imageKey++
            hasChanges = true
            saveChanges()
        }
    }

    // Camera permission launcher
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            // Create temp file and launch camera
            val photoFile = File(context.filesDir, "receipt_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                photoFile
            )
            photoUri = uri
            cameraLauncher.launch(uri)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.expense_details)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = {
                        // Duplicate what is on screen, including edits not yet
                        // saved back to the list, so the new entry matches.
                        onDuplicate(
                            expense.copy(
                                amount = amount.toDoubleOrNull() ?: expense.amount,
                                paymentMethod = paymentMethod,
                                category = category.ifBlank { null },
                                merchant = merchant.ifBlank { null },
                                description = description.ifBlank { null }
                            )
                        )
                    }) {
                        Icon(
                            Icons.Default.ContentCopy,
                            contentDescription = stringResource(R.string.duplicate_expense)
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Main expense details card
            Card {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Amount - always editable on click
                    if (editingField == "amount") {
                        OutlinedTextField(
                            value = amount,
                            onValueChange = {
                                amount = it
                                hasChanges = true
                            },
                            label = { Text(stringResource(R.string.amount)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = {
                                amount = expense.amount.toString()
                                editingField = null
                                hasChanges = false
                            }) {
                                Text(stringResource(R.string.cancel))
                            }
                            TextButton(onClick = {
                                saveChanges()
                                editingField = null
                            }) {
                                Text(stringResource(R.string.save))
                            }
                        }
                    } else {
                        Text(
                            CurrencyHelper.formatCurrency(expense.amount, expense.currency),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { editingField = "amount" }
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    }

                    // Payment Method - clickable to change
                    ExposedDropdownMenuBox(
                        expanded = showPaymentMethodMenu,
                        onExpandedChange = { showPaymentMethodMenu = !showPaymentMethodMenu }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .clickable { showPaymentMethodMenu = true },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.payment_method), style = MaterialTheme.typography.labelMedium)
                            Text(
                                paymentMethod,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        ExposedDropdownMenu(
                            expanded = showPaymentMethodMenu,
                            onDismissRequest = { showPaymentMethodMenu = false }
                        ) {
                            paymentMethods.filter { it.isActive }.forEach { method ->
                                DropdownMenuItem(
                                    text = { Text(method.name) },
                                    onClick = {
                                        paymentMethod = method.name
                                        showPaymentMethodMenu = false
                                        hasChanges = true
                                        saveChanges()
                                    }
                                )
                            }
                        }
                    }

                    // Category - clickable to change
                    ExposedDropdownMenuBox(
                        expanded = showCategoryMenu,
                        onExpandedChange = { showCategoryMenu = !showCategoryMenu }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .clickable { showCategoryMenu = true },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.category), style = MaterialTheme.typography.labelMedium)
                            Text(
                                category.ifBlank { stringResource(R.string.not_set) },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (category.isBlank())
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                else MaterialTheme.colorScheme.primary
                            )
                        }
                        ExposedDropdownMenu(
                            expanded = showCategoryMenu,
                            onDismissRequest = { showCategoryMenu = false }
                        ) {
                            categories.filter { it.isActive }.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat.name) },
                                    onClick = {
                                        category = cat.name
                                        showCategoryMenu = false
                                        hasChanges = true
                                        saveChanges()
                                    }
                                )
                            }
                        }
                    }

                    // Vendor - clickable to edit with autocomplete
                    if (editingField == "merchant") {
                        ExposedDropdownMenuBox(
                            expanded = vendorExpanded && filteredVendors.isNotEmpty(),
                            onExpandedChange = { }
                        ) {
                            OutlinedTextField(
                                value = merchant,
                                onValueChange = {
                                    merchant = it
                                    vendorExpanded = it.isNotBlank()
                                    hasChanges = true
                                },
                                label = { Text(stringResource(R.string.vendor)) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable),
                                singleLine = true,
                                placeholder = { Text(stringResource(R.string.vendor_placeholder)) }
                            )

                            if (filteredVendors.isNotEmpty()) {
                                ExposedDropdownMenu(
                                    expanded = vendorExpanded,
                                    onDismissRequest = { vendorExpanded = false }
                                ) {
                                    filteredVendors.take(5).forEach { vendor ->
                                        DropdownMenuItem(
                                            text = { Text(vendor) },
                                            onClick = {
                                                merchant = vendor
                                                vendorExpanded = false
                                                hasChanges = true
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = {
                                merchant = expense.merchant ?: ""
                                editingField = null
                                vendorExpanded = false
                                hasChanges = false
                            }) {
                                Text(stringResource(R.string.cancel))
                            }
                            TextButton(onClick = {
                                saveChanges()
                                editingField = null
                                vendorExpanded = false
                            }) {
                                Text(stringResource(R.string.save))
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingField = "merchant" },
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(stringResource(R.string.vendor), style = MaterialTheme.typography.labelMedium)
                            Text(
                                merchant.ifBlank { stringResource(R.string.not_set) },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (merchant.isBlank())
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Description - clickable to edit
                    if (editingField == "description") {
                        OutlinedTextField(
                            value = description,
                            onValueChange = {
                                description = it
                                hasChanges = true
                            },
                            label = { Text(stringResource(R.string.description)) },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            maxLines = 4,
                            placeholder = { Text(stringResource(R.string.notes_placeholder)) }
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = {
                                description = expense.description ?: ""
                                editingField = null
                                hasChanges = false
                            }) {
                                Text(stringResource(R.string.cancel))
                            }
                            TextButton(onClick = {
                                saveChanges()
                                editingField = null
                            }) {
                                Text(stringResource(R.string.save))
                            }
                        }
                    } else if (description.isNotBlank()) {
                        Column(modifier = Modifier.clickable { editingField = "description" }) {
                            Text(stringResource(R.string.description), style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                description,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingField = "description" },
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(stringResource(R.string.description), style = MaterialTheme.typography.labelMedium)
                            Text(
                                stringResource(R.string.add_notes),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Receipt Photo
            Card {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.receipt_photo), style = MaterialTheme.typography.labelMedium)
                        Row {
                            if (photoUri != null) {
                                TextButton(onClick = {
                                    photoUri = null
                                    hasChanges = true
                                    saveChanges()
                                }) {
                                    Text(stringResource(R.string.remove))
                                }
                            }
                            IconButton(onClick = { showPhotoOptions = true }) {
                                Icon(Icons.Default.AddCircle, contentDescription = stringResource(R.string.add_photo))
                            }
                        }
                    }
                    if (photoUri != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        key(imageKey) {
                            AsyncImage(
                                model = photoUri,
                                contentDescription = stringResource(R.string.receipt_photo),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clickable { showPhotoDialog = true },
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                }
            }

            // Location
            val lat = currentLocation?.first ?: expense.latitude
            val lon = currentLocation?.second ?: expense.longitude

            if (lat != null && lon != null) {
                Card {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.location), style = MaterialTheme.typography.labelMedium)
                            IconButton(onClick = {
                                onCaptureLocation()
                                hasChanges = true
                            }) {
                                Icon(Icons.Default.LocationOn, contentDescription = stringResource(R.string.update_location))
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "${String.format("%.6f", lat)}, ${String.format("%.6f", lon)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (expense.locationAddress != null) {
                            Text(
                                expense.locationAddress,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Metadata
            Card {
                Column(modifier = Modifier.padding(12.dp)) {
                    // The configuration-aware locale, so a language change recomposes.
                    val dateFormat = SimpleDateFormat(
                        "MMM dd, yyyy 'at' hh:mm a",
                        LocalResources.current.configuration.locales[0]
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            dateFormat.format(Date(expense.timestamp)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Surface(
                            color = if (expense.isSynced)
                                MaterialTheme.colorScheme.primaryContainer
                            else
                                MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                if (expense.isSynced) stringResource(R.string.synced) else stringResource(R.string.not_synced),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    if (expense.lastSyncError != null || expense.syncAttempts > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            if (expense.lastSyncError != null)
                                stringResource(R.string.sync_error, expense.lastSyncError)
                            else
                                stringResource(R.string.sync_attempts, expense.syncAttempts),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }

    // Photo options bottom sheet
    if (showPhotoOptions) {
        val sheetState = rememberModalBottomSheetState()

        ModalBottomSheet(
            onDismissRequest = { showPhotoOptions = false },
            sheetState = sheetState,
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    stringResource(R.string.add_receipt_photo),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                // Camera option - primary action
                Button(
                    onClick = {
                        showPhotoOptions = false
                        when (PackageManager.PERMISSION_GRANTED) {
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) -> {
                                val photoFile = File(
                                    context.filesDir,
                                    "receipt_${System.currentTimeMillis()}.jpg"
                                )
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    photoFile
                                )
                                photoUri = uri
                                cameraLauncher.launch(uri)
                            }
                            else -> {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Text(stringResource(R.string.take_photo_camera), style = MaterialTheme.typography.titleMedium)
                }

                HorizontalDivider()

                // Gallery option - secondary action
                OutlinedButton(
                    onClick = {
                        showPhotoOptions = false
                        galleryLauncher.launch("image/*")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Text(stringResource(R.string.choose_from_gallery), style = MaterialTheme.typography.titleMedium)
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Zoomable photo dialog
    if (showPhotoDialog && photoUri != null) {
        Dialog(onDismissRequest = { showPhotoDialog = false }) {
            var scale by remember { mutableStateOf(1f) }
            var offset by remember { mutableStateOf(Offset.Zero) }

            val state = rememberTransformableState { zoomChange, panChange, _ ->
                scale = (scale * zoomChange).coerceIn(1f, 5f)

                val maxX = (scale - 1) * 1000f
                val maxY = (scale - 1) * 1000f
                offset = Offset(
                    x = (offset.x + panChange.x).coerceIn(-maxX, maxX),
                    y = (offset.y + panChange.y).coerceIn(-maxY, maxY)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { showPhotoDialog = false },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = photoUri,
                    contentDescription = stringResource(R.string.receipt_photo_zoomed),
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offset.x,
                            translationY = offset.y
                        )
                        .transformable(state = state),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}
