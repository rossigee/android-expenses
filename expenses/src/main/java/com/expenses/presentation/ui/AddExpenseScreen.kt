package com.expenses.presentation.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.expenses.R
import com.expenses.data.local.entity.Expense
import com.expenses.data.model.VendorDirectoryEntry
import com.expenses.data.model.VendorUsualItem
import com.expenses.data.remote.ReceiptAnalysis
import com.expenses.presentation.viewmodel.CategoryViewModel
import com.expenses.presentation.viewmodel.ExpenseViewModel
import com.expenses.presentation.viewmodel.PaymentMethodViewModel
import com.expenses.presentation.viewmodel.VendorViewModel
import com.expenses.util.filterDescriptionSuggestions
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date

@Suppress("DEPRECATION")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddExpenseScreen(
    onAddExpense: (Double, String, String?, String?, String?, Pair<Double, Double>?, String?, Long?) -> Unit,
    onNavigateBack: () -> Unit,
    onCaptureLocation: () -> Unit,
    onCapturePhoto: () -> Unit,
    onPickPhoto: () -> Unit,
    onLookupVendorHistory: suspend (String) -> Expense?,
    currentLocation: Pair<Double, Double>?,
    currentPhotoUri: String?,
    photoTakenAt: Long?,
    receiptAnalysis: ReceiptAnalysis? = null,
    // A historical entry being duplicated ("backfill"): every field starts
    // from it except the timestamp, which defaults to now so only the time
    // needs adjusting.
    initialExpense: Expense? = null,
    paymentMethodViewModel: PaymentMethodViewModel = hiltViewModel(),
    categoryViewModel: CategoryViewModel = hiltViewModel(),
    vendorViewModel: VendorViewModel = hiltViewModel(),
    expenseViewModel: ExpenseViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val paymentMethods by paymentMethodViewModel.paymentMethods.collectAsState()
    val categories by categoryViewModel.categories.collectAsState()
    val commonVendors by vendorViewModel.commonVendors.collectAsState()
    val vendorDirectory by vendorViewModel.directory.collectAsState()
    val descriptionHistory by expenseViewModel.previousDescriptions.collectAsState()
    val scope = rememberCoroutineScope()

    // rememberSaveable: a rotation recreates the activity, and the expense
    // being typed must survive it.
    var amount by rememberSaveable { mutableStateOf(initialExpense?.amount?.let(::amountToInput) ?: "") }
    var paymentMethod by rememberSaveable { mutableStateOf(initialExpense?.paymentMethod ?: "") }
    var category by rememberSaveable { mutableStateOf(initialExpense?.category ?: "") }
    var merchant by rememberSaveable { mutableStateOf(initialExpense?.merchant ?: "") }
    var description by rememberSaveable { mutableStateOf(initialExpense?.description ?: "") }
    var paymentMethodExpanded by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var vendorExpanded by remember { mutableStateOf(false) }
    var descriptionFocused by remember { mutableStateOf(false) }

    // Photo-first step: shown until a photo exists or the user skips.
    // Saved across rotation: once the user skipped or attached a photo, a
    // rotation must not send them back to the photo step and hide the form.
    var showPhotoStep by rememberSaveable {
        // A duplicate carries no photo: the receipt belongs to the original.
        mutableStateOf(initialExpense == null && currentPhotoUri == null)
    }
    LaunchedEffect(currentPhotoUri) {
        if (currentPhotoUri != null) showPhotoStep = false
    }

    // Timestamp of the expense: defaults to when the photo was taken, or to
    // now when duplicating a historical entry (the missed expense is being
    // backfilled, so only its time needs adjusting).
    var timestamp by rememberSaveable {
        mutableStateOf(if (initialExpense != null) System.currentTimeMillis() else photoTakenAt)
    }
    LaunchedEffect(photoTakenAt) { if (photoTakenAt != null) timestamp = photoTakenAt }

    // GPS-derived suggestions.
    var suggestedVendor by remember { mutableStateOf<Pair<VendorDirectoryEntry, Double>?>(null) }
    var lastTransaction by remember { mutableStateOf<Expense?>(null) }
    var suggestionApplied by remember { mutableStateOf(false) }
    var quickItems by remember { mutableStateOf<List<VendorUsualItem>>(emptyList()) }

    // Fill category/amount/payment/description from a vendor without
    // clobbering what the user already typed. Shared by the GPS suggestion and
    // an explicit vendor selection.
    // [overwriteDerived] is set for an explicit vendor selection: the category
    // and payment method then replace the automatic defaults, while amount and
    // description still only fill blanks.
    suspend fun applyVendorDefaults(
        name: String,
        entry: VendorDirectoryEntry?,
        overwriteDerived: Boolean = false
    ) {
        quickItems = entry?.usualItems.orEmpty()
        val last = onLookupVendorHistory(name)
        lastTransaction = last
        val vendorCategory = entry?.category ?: last?.category
        if (vendorCategory != null && categories.any { it.name == vendorCategory } &&
            (overwriteDerived || category.isBlank())) {
            category = vendorCategory
        }
        if (last != null) {
            if (amount.isBlank()) amount = last.amount.toString()
            if (overwriteDerived || paymentMethod.isBlank()) paymentMethod = last.paymentMethod
            if (description.isBlank()) description = last.description ?: ""
        }
    }

    // Ask for a location fix as soon as the screen opens.
    LaunchedEffect(Unit) { onCaptureLocation() }

    LaunchedEffect(currentLocation, showPhotoStep) {
        if (showPhotoStep || suggestionApplied) return@LaunchedEffect
        val location = currentLocation ?: return@LaunchedEffect
        suggestionApplied = true

        val nearby = vendorViewModel.nearbyVendors(location.first, location.second)
        val best = nearby.firstOrNull() ?: return@LaunchedEffect
        suggestedVendor = best
        if (merchant.isBlank()) merchant = best.first.name
        applyVendorDefaults(best.first.name, best.first)
    }

    // Pre-fill from the (future) LocalAI receipt analysis.
    LaunchedEffect(receiptAnalysis) {
        receiptAnalysis?.let { analysis ->
            analysis.vendor?.let { if (merchant.isBlank()) merchant = it }
            analysis.category?.let { if (category.isBlank()) category = it }
            analysis.amount?.let { if (amount.isBlank()) amount = it.toString() }
        }
    }

    // Vendors offered for selection: locally used names plus the curated
    // directory synced from Odoo (which carries the category to default).
    val vendorOptions = remember(commonVendors, vendorDirectory) {
        (commonVendors + vendorDirectory.map { it.name }).distinct()
    }
    // Filter vendors based on input
    val filteredVendors = remember(merchant, vendorOptions) {
        if (merchant.isBlank()) {
            vendorOptions
        } else {
            vendorOptions.filter { it.contains(merchant, ignoreCase = true) }
        }
    }

    // Set default payment method
    LaunchedEffect(paymentMethods) {
        if (paymentMethod.isEmpty() && paymentMethods.isNotEmpty()) {
            paymentMethod = paymentMethods.first().name
        }
    }

    val openDateTimePicker: () -> Unit = {
        val calendar = Calendar.getInstance().apply {
            timestamp?.let { timeInMillis = it }
        }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                calendar.set(year, month, day)
                TimePickerDialog(
                    context,
                    { _, hour, minute ->
                        calendar.set(Calendar.HOUR_OF_DAY, hour)
                        calendar.set(Calendar.MINUTE, minute)
                        timestamp = calendar.timeInMillis
                    },
                    calendar.get(Calendar.HOUR_OF_DAY),
                    calendar.get(Calendar.MINUTE),
                    true
                ).show()
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    if (showPhotoStep) {
        PhotoStep(
            onCapturePhoto = onCapturePhoto,
            onPickPhoto = onPickPhoto,
            onSkip = { showPhotoStep = false },
            onNavigateBack = onNavigateBack
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.add_expense)) },
                navigationIcon = {
                    TextButton(onClick = onNavigateBack) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Amount and Payment Method share one row: together they are the
            // two required fields at entry time.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Amount field (required)
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(stringResource(R.string.amount_required)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )

                // Payment Method dropdown (required)
                ExposedDropdownMenuBox(
                    expanded = paymentMethodExpanded,
                    onExpandedChange = { paymentMethodExpanded = !paymentMethodExpanded },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = paymentMethod,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.payment_method_required)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = paymentMethodExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = paymentMethodExpanded,
                        onDismissRequest = { paymentMethodExpanded = false }
                    ) {
                        paymentMethods.filter { it.isActive }.forEach { method ->
                            DropdownMenuItem(
                                text = { Text(method.name) },
                                onClick = {
                                    paymentMethod = method.name
                                    paymentMethodExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // Timestamp, defaulting to the photo's capture time.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { openDateTimePicker() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // The configuration-aware locale, so a language change recomposes.
                val formatted = SimpleDateFormat(
                    "MMM dd, yyyy HH:mm",
                    LocalResources.current.configuration.locales[0]
                )
                    .format(Date(timestamp ?: System.currentTimeMillis()))
                Text(
                    stringResource(R.string.timestamp_label, formatted),
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    if (photoTakenAt != null) stringResource(R.string.from_photo)
                    else stringResource(R.string.change),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // GPS-derived hint
            suggestedVendor?.let { (vendor, distance) ->
                Text(
                    stringResource(R.string.nearby_vendor, vendor.name, distance.toInt()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            lastTransaction?.let { last ->
                Text(
                    stringResource(R.string.last_transaction, last.amount.toString()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            // Vendor first: picking one defaults the category (and the last
            // amount/payment/description). Without a vendor the user goes
            // straight to the category, as for a place not visited often.
            ExposedDropdownMenuBox(
                expanded = vendorExpanded && filteredVendors.isNotEmpty(),
                onExpandedChange = { vendorExpanded = it && filteredVendors.isNotEmpty() }
            ) {
                OutlinedTextField(
                    value = merchant,
                    onValueChange = { value ->
                        merchant = value
                        vendorExpanded = value.isNotBlank()
                        // Typing the full vendor name is a selection too: apply
                        // the same defaults as picking it from the list.
                        val match = vendorOptions.firstOrNull {
                            it.equals(value.trim(), ignoreCase = true)
                        }
                        if (match != null) {
                            scope.launch {
                                applyVendorDefaults(
                                    match,
                                    vendorDirectory.firstOrNull {
                                        it.name.equals(match, ignoreCase = true)
                                    },
                                    overwriteDerived = true
                                )
                            }
                        }
                    },
                    label = { Text(stringResource(R.string.vendor)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable),
                    singleLine = true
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
                                    scope.launch {
                                        applyVendorDefaults(
                                            vendor,
                                            vendorDirectory.firstOrNull {
                                                it.name.equals(vendor, ignoreCase = true)
                                            },
                                            overwriteDerived = true
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // One-tap usual items for this vendor (configured in Odoo).
            if (quickItems.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickItems.forEach { quick ->
                        SuggestionChip(
                            onClick = {
                                amount = quick.amount.toString()
                                description = quick.name
                                val quickCategory = quick.category
                                if (quickCategory != null &&
                                    categories.any { it.name == quickCategory }
                                ) {
                                    category = quickCategory
                                }
                            },
                            label = { Text("${quick.name} · ${quick.amount}") }
                        )
                    }
                }
            }

            // Category dropdown (optional)
            ExposedDropdownMenuBox(
                expanded = categoryExpanded,
                onExpandedChange = { categoryExpanded = !categoryExpanded }
            ) {
                OutlinedTextField(
                    value = category,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.category)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(
                    expanded = categoryExpanded,
                    onDismissRequest = { categoryExpanded = false }
                ) {
                    categories.filter { it.isActive }.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat.name) },
                            onClick = {
                                category = cat.name
                                categoryExpanded = false
                            }
                        )
                    }
                }
            }

            // Description field (optional), with suggestions drawn from
            // previous entries so recurring descriptions stay consistent.
            // Chips (not a popup) so the suggestions are always visible and
            // one tap away while the field is focused.
            val descriptionSuggestions = remember(descriptionHistory, description) {
                filterDescriptionSuggestions(descriptionHistory, description)
            }
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(stringResource(R.string.description)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focus -> descriptionFocused = focus.isFocused },
                maxLines = 3
            )
            if (descriptionFocused && descriptionSuggestions.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    descriptionSuggestions.forEach { suggestion ->
                        SuggestionChip(
                            onClick = { description = suggestion },
                            label = { Text(suggestion) }
                        )
                    }
                }
            }

            // Photo capture button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentPhotoUri != null) {
                    Text(
                        stringResource(R.string.receipt_photo),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Text(
                        stringResource(R.string.no_photo),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = onCapturePhoto,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(
                        Icons.Default.CameraAlt,
                        contentDescription = stringResource(R.string.take_photo),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.take_photo))
                }
            }

            // Location status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentLocation != null) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.location_captured),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "${String.format("%.6f", currentLocation.first)}, ${String.format("%.6f", currentLocation.second)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Text(
                        stringResource(R.string.locating),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TextButton(onClick = onCaptureLocation) {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = stringResource(R.string.add_location),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.add_location))
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Save button
            Button(
                onClick = {
                    val amountValue = amount.toDoubleOrNull()
                    if (amountValue != null && amountValue > 0) {
                        // Save vendor to common vendors if it's new
                        if (merchant.isNotBlank()) {
                            vendorViewModel.addVendor(merchant)
                        }

                        onAddExpense(
                            amountValue,
                            paymentMethod,
                            category.ifBlank { null },
                            merchant.ifBlank { null },
                            description.ifBlank { null },
                            currentLocation,
                            currentPhotoUri,
                            timestamp
                        )
                        onNavigateBack()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = amount.toDoubleOrNull()?.let { it > 0 } == true
            ) {
                Text(stringResource(R.string.save_expense))
            }
        }
    }
}

@Composable
private fun PhotoStep(
    onCapturePhoto: () -> Unit,
    onPickPhoto: () -> Unit,
    onSkip: () -> Unit,
    onNavigateBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.attach_receipt)) },
                navigationIcon = {
                    TextButton(onClick = onNavigateBack) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
        ) {
            Icon(
                Icons.Default.CameraAlt,
                contentDescription = null,
                modifier = Modifier.size(72.dp),
                tint = MaterialTheme.colorScheme.primary
            )

            Button(
                onClick = onCapturePhoto,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.take_photo))
            }

            OutlinedButton(
                onClick = onPickPhoto,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.choose_from_gallery))
            }

            TextButton(onClick = onSkip) {
                Text(stringResource(R.string.skip))
            }
        }
    }
}

// The amount field is text: show 12.5 as "12.5" and 12.0 as "12", so a
// duplicated entry reads like the number that was originally entered.
internal fun amountToInput(amount: Double): String =
    BigDecimal.valueOf(amount).stripTrailingZeros().toPlainString()
