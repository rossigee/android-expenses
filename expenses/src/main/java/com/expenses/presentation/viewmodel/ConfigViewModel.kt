package com.expenses.presentation.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expenses.util.ConfigurationManager
import com.expenses.util.FetchResult
import com.expenses.util.ImportResult
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class ConfigViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val configurationManager: ConfigurationManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<ConfigUiState>(ConfigUiState.Idle)
    val uiState: StateFlow<ConfigUiState> = _uiState.asStateFlow()

    fun exportConfiguration(uri: Uri) {
        viewModelScope.launch {
            _uiState.value = ConfigUiState.Loading
            try {
                val jsonString = configurationManager.exportConfiguration()

                val outputStream = context.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("Could not open the selected file for writing")
                outputStream.use { it.write(jsonString.toByteArray()) }

                _uiState.value = ConfigUiState.ExportSuccess
            } catch (e: Exception) {
                _uiState.value = ConfigUiState.Error("Export failed: ${e.message}")
            }
        }
    }

    fun importConfiguration(uri: Uri) {
        viewModelScope.launch {
            _uiState.value = ConfigUiState.Loading
            try {
                val jsonString = context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    inputStream.bufferedReader().readText()
                } ?: throw Exception("Could not read file")

                when (val result = configurationManager.importConfiguration(jsonString)) {
                    is ImportResult.Success -> {
                        _uiState.value = ConfigUiState.ImportSuccess(
                            paymentMethods = result.paymentMethodsCount,
                            categories = result.categoriesCount,
                            vendors = result.vendorsCount
                        )
                    }
                    is ImportResult.Error -> {
                        _uiState.value = ConfigUiState.Error(result.message)
                    }
                }
            } catch (e: Exception) {
                _uiState.value = ConfigUiState.Error("Import failed: ${e.message}")
            }
        }
    }

    fun importConfigurationFromUrl(url: String) {
        viewModelScope.launch {
            _uiState.value = ConfigUiState.Loading
            try {
                when (val fetchResult = configurationManager.fetchConfigurationFromUrl(url)) {
                    is FetchResult.Success -> {
                        when (val importResult = configurationManager.importConfiguration(fetchResult.jsonString)) {
                            is ImportResult.Success -> {
                                _uiState.value = ConfigUiState.ImportSuccess(
                                    paymentMethods = importResult.paymentMethodsCount,
                                    categories = importResult.categoriesCount,
                                    vendors = importResult.vendorsCount
                                )
                            }
                            is ImportResult.Error -> {
                                _uiState.value = ConfigUiState.Error(importResult.message)
                            }
                        }
                    }
                    is FetchResult.Error -> {
                        _uiState.value = ConfigUiState.Error(fetchResult.message)
                    }
                }
            } catch (e: Exception) {
                _uiState.value = ConfigUiState.Error("Import from URL failed: ${e.message}")
            }
        }
    }

    fun resetState() {
        _uiState.value = ConfigUiState.Idle
    }
}

sealed class ConfigUiState {
    data object Idle : ConfigUiState()
    data object Loading : ConfigUiState()
    data object ExportSuccess : ConfigUiState()
    data class ImportSuccess(
        val paymentMethods: Int,
        val categories: Int,
        val vendors: Int
    ) : ConfigUiState()
    data class Error(val message: String) : ConfigUiState()
}
