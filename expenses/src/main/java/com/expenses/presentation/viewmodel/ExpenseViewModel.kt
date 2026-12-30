package com.expenses.presentation.viewmodel

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import java.io.File
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.expenses.data.local.SettingsDataStore
import com.expenses.data.local.entity.Expense
import com.expenses.data.repository.ExpenseRepository
import com.expenses.data.repository.ImageUploadRepository
import com.expenses.presentation.state.SyncUiState
import com.expenses.presentation.state.latestSyncUiState
import com.expenses.presentation.state.mergeSyncUiStates
import com.expenses.presentation.state.toSyncUiState
import com.expenses.worker.ImageUploadWorker
import com.expenses.worker.SyncWorker
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.expenses.R

@HiltViewModel
class ExpenseViewModel @Inject constructor(
    private val repository: ExpenseRepository,
    private val imageUploadRepository: ImageUploadRepository,
    private val settingsDataStore: SettingsDataStore,
    private val receiptAnalyzer: com.expenses.data.remote.ReceiptAnalyzer,
    @ApplicationContext private val context: Context
) : ViewModel() {

    internal val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    private val showSyncedExpenses = MutableStateFlow(false)
    val showSynced: StateFlow<Boolean> = showSyncedExpenses.asStateFlow()

    val expenses: StateFlow<List<Expense>> = combine(
        repository.getAllExpenses(),
        showSyncedExpenses
    ) { all, showSynced ->
        if (showSynced) all else all.filterNot { it.isSynced }
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    /**
     * Previously used descriptions for the add-form autocomplete, most used
     * first, so recurring entries are repeated consistently.
     */
    val previousDescriptions: StateFlow<List<String>> = repository
        .observePreviousDescriptions()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun toggleShowSynced() {
        showSyncedExpenses.value = !showSyncedExpenses.value
    }

    val unsyncedCount: StateFlow<Int> = repository.getUnsyncedCount()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val pendingImageUploads: StateFlow<Int> = imageUploadRepository.observePendingCount()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val lastSyncedAt: StateFlow<Long?> = repository.getLastSyncedAt()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    fun syncNow() {
        Log.i("ExpenseViewModel", "Manual sync requested")
        SyncWorker.scheduleImmediateSync(context)
    }

    /**
     * Live status of the most recent sync request, for progress and error
     * feedback in the list screen. Covers both the immediate (manual) run and
     * the periodic background run, so a background failure is visible too.
     */
    val syncState: StateFlow<SyncUiState> = combine(
        WorkManager
            .getInstance(context)
            .getWorkInfosForUniqueWorkFlow("${SyncWorker.WORK_NAME}_immediate")
            .map { it.latestSyncUiState() },
        WorkManager
            .getInstance(context)
            .getWorkInfosForUniqueWorkFlow(SyncWorker.WORK_NAME)
            .map { it.latestSyncUiState() },
    ) { immediate, periodic -> mergeSyncUiStates(immediate, periodic) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SyncUiState.Idle
        )

    private val _uiState = MutableStateFlow(ExpenseUiState())
    val uiState: StateFlow<ExpenseUiState> = _uiState.asStateFlow()

    private val _currentLocation = MutableStateFlow<Pair<Double, Double>?>(null)
    val currentLocation: StateFlow<Pair<Double, Double>?> = _currentLocation.asStateFlow()

    private val _currentPhotoUri = MutableStateFlow<String?>(null)
    val currentPhotoUri: StateFlow<String?> = _currentPhotoUri.asStateFlow()

    private val _receiptAnalysis = MutableStateFlow<com.expenses.data.remote.ReceiptAnalysis?>(null)
    val receiptAnalysis: StateFlow<com.expenses.data.remote.ReceiptAnalysis?> =
        _receiptAnalysis.asStateFlow()

    private val _selectedExpense = MutableStateFlow<Expense?>(null)
    val selectedExpense: StateFlow<Expense?> = _selectedExpense.asStateFlow()

    fun addExpense(
        amount: Double,
        paymentMethod: String,
        category: String? = null,
        merchant: String? = null,
        description: String? = null,
        location: Pair<Double, Double>? = null,
        photoUri: String? = null,
        timestamp: Long? = null
    ) {
        viewModelScope.launch {
            try {
                // Get current currency from settings
                val currency = settingsDataStore.appCurrency.first()

                val expense = Expense(
                    amount = amount,
                    currency = currency,
                    paymentMethod = paymentMethod,
                    category = category,
                    merchant = merchant,
                    description = description,
                    latitude = location?.first,
                    longitude = location?.second,
                    receiptPhotoPath = photoUri,
                    timestamp = timestamp ?: System.currentTimeMillis()
                )
                repository.addExpense(expense)

                // Queue photo for upload if present
                if (photoUri != null) {
                    queueImageForUpload(expense.id, photoUri)
                }

                _currentLocation.value = null // Clear location after adding
                _currentPhotoUri.value = null // Clear photo after adding
                _uiState.update { it.copy(
                    message = context.getString(R.string.msg_expense_added),
                    isError = false
                )}
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    message = "Failed to add expense: ${e.message}",
                    isError = true
                )}
            }
        }
    }

    fun updateExpense(expense: Expense) {
        viewModelScope.launch {
            try {
                // A user edit re-queues the expense for sync
                repository.updateExpense(expense.copy(syncAttempts = 0))
                if (_selectedExpense.value?.id == expense.id) {
                    _selectedExpense.value = expense
                }
                _uiState.update { it.copy(
                    message = context.getString(R.string.msg_expense_updated),
                    isError = false
                )}
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    message = "Failed to update expense: ${e.message}",
                    isError = true
                )}
            }
        }
    }

    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            try {
                deleteReceiptFiles(expense.receiptPhotoPath)
                imageUploadRepository.deleteUploadsForExpense(expense.id)
                repository.deleteExpense(expense)
                if (_selectedExpense.value?.id == expense.id) {
                    _selectedExpense.value = null
                }
                _uiState.update { it.copy(
                    message = context.getString(R.string.msg_expense_deleted),
                    isError = false
                )}
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    message = "Failed to delete expense: ${e.message}",
                    isError = true
                )}
            }
        }
    }

    fun selectExpense(expense: Expense) {
        _selectedExpense.value = expense
        _currentLocation.value = null // Reset location when selecting new expense
        _currentPhotoUri.value = null // Reset photo when selecting new expense
    }

    fun clearSelection() {
        _selectedExpense.value = null
        _currentLocation.value = null
        _currentPhotoUri.value = null
    }

    fun setPhotoUri(uri: String?) {
        _currentPhotoUri.value = uri
        _receiptAnalysis.value = null
        if (uri != null) {
            viewModelScope.launch {
                // Seam for the LocalAI vision round-trip; currently a no-op.
                _receiptAnalysis.value = receiptAnalyzer.analyze(uri)
            }
        }
    }

    suspend fun lastExpenseForVendor(name: String): Expense? =
        repository.getLastExpenseForMerchant(name)

    fun captureCurrentLocation() {
        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            _uiState.update { it.copy(
                message = context.getString(R.string.msg_location_permission_required),
                isError = true
            )}
            return
        }

        viewModelScope.launch {
            try {
                val cancellationTokenSource = CancellationTokenSource()
                fusedLocationClient.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    cancellationTokenSource.token
                ).addOnSuccessListener { location ->
                    if (location != null) {
                        _currentLocation.value = Pair(location.latitude, location.longitude)
                        _uiState.update { it.copy(
                            message = context.getString(R.string.location_captured),
                            isError = false
                        )}
                    } else {
                        _uiState.update { it.copy(
                            message = context.getString(R.string.msg_unable_to_get_location),
                            isError = true
                        )}
                    }
                }.addOnFailureListener { e ->
                    _uiState.update { it.copy(
                        message = "Failed to get location: ${e.message}",
                        isError = true
                    )}
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    message = "Failed to get location: ${e.message}",
                    isError = true
                )}
            }
        }
    }

    fun showMessage(message: String, isError: Boolean = true) {
        _uiState.update { it.copy(message = message, isError = isError) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    /**
     * Best-effort removal of the local receipt image referenced by an expense.
     * Handles content:// URIs (gallery/camera via FileProvider, mapped back to
     * filesDir), file:// URIs and plain paths.
     */
    private fun deleteReceiptFiles(path: String?) {
        if (path.isNullOrBlank()) return
        try {
            when {
                path.startsWith("content://") -> {
                    val name = android.net.Uri.parse(path).lastPathSegment ?: return
                    listOf(
                        File(File(context.filesDir, "receipts"), name),
                        File(context.filesDir, name)
                    ).forEach { if (it.exists()) it.delete() }
                }
                path.startsWith("file://") -> {
                    android.net.Uri.parse(path).path?.let { File(it).delete() }
                }
                else -> File(path).delete()
            }
        } catch (e: Exception) {
            Log.w("ExpenseViewModel", "Could not delete receipt file: $path", e)
        }
    }

    fun queueImageForUpload(expenseId: String, localFilePath: String) {
        viewModelScope.launch {
            try {
                imageUploadRepository.queueImageForUpload(expenseId, localFilePath)

                // Trigger immediate upload when online
                ImageUploadWorker.scheduleImmediateUpload(context)

                _uiState.update { it.copy(
                    message = context.getString(R.string.msg_image_queued),
                    isError = false
                )}
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    message = "Failed to queue image: ${e.message}",
                    isError = true
                )}
            }
        }
    }

}

data class ExpenseUiState(
    val message: String? = null,
    val isError: Boolean = false
)


