package com.expenses.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expenses.data.local.entity.Category
import com.expenses.data.repository.CategoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CategoryViewModel @Inject constructor(
    private val repository: CategoryRepository
) : ViewModel() {

    val categories: StateFlow<List<Category>> = repository.getAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun add(name: String) {
        viewModelScope.launch {
            val currentList = categories.value
            val newSortOrder = currentList.maxOfOrNull { it.sortOrder }?.plus(1) ?: 0
            repository.insert(
                Category(
                    name = name,
                    sortOrder = newSortOrder
                )
            )
        }
    }

    fun update(category: Category) {
        viewModelScope.launch {
            repository.update(category)
        }
    }

    fun delete(category: Category) {
        viewModelScope.launch {
            repository.delete(category)
        }
    }

    fun reorder(categories: List<Category>) {
        viewModelScope.launch {
            repository.reorderAll(categories)
        }
    }
}
