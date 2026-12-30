package com.expenses.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expenses.data.local.entity.PaymentMethod
import com.expenses.data.repository.PaymentMethodRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PaymentMethodViewModel @Inject constructor(
    private val repository: PaymentMethodRepository
) : ViewModel() {

    val paymentMethods: StateFlow<List<PaymentMethod>> = repository.getAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun add(name: String) {
        viewModelScope.launch {
            val currentList = paymentMethods.value
            val newSortOrder = currentList.maxOfOrNull { it.sortOrder }?.plus(1) ?: 0
            repository.insert(
                PaymentMethod(
                    name = name,
                    sortOrder = newSortOrder
                )
            )
        }
    }

    fun update(paymentMethod: PaymentMethod) {
        viewModelScope.launch {
            repository.update(paymentMethod)
        }
    }

    fun delete(paymentMethod: PaymentMethod) {
        viewModelScope.launch {
            repository.delete(paymentMethod)
        }
    }

    fun reorder(paymentMethods: List<PaymentMethod>) {
        viewModelScope.launch {
            repository.reorderAll(paymentMethods)
        }
    }
}
