package com.expenses.data.repository

import com.expenses.data.local.dao.CategoryDao
import com.expenses.data.local.entity.Category
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CategoryRepository @Inject constructor(
    private val categoryDao: CategoryDao
) {

    fun getAllActive(): Flow<List<Category>> = categoryDao.getAllActive()

    fun getAll(): Flow<List<Category>> = categoryDao.getAll()

    suspend fun getById(id: String): Category? = categoryDao.getById(id)

    suspend fun insert(category: Category) {
        categoryDao.insert(category)
    }

    suspend fun insertAll(categories: List<Category>) {
        categoryDao.insertAll(categories)
    }

    suspend fun update(category: Category) {
        categoryDao.update(category)
    }

    suspend fun delete(category: Category) {
        categoryDao.delete(category)
    }

    suspend fun updateSortOrder(id: String, newOrder: Int) {
        categoryDao.updateSortOrder(id, newOrder)
    }

    suspend fun reorderAll(categories: List<Category>) {
        categories.forEachIndexed { index, category ->
            categoryDao.updateSortOrder(category.id, index)
        }
    }

    suspend fun getCount(): Int = categoryDao.getCount()

    suspend fun initializeDefaults() {
        if (getCount() == 0) {
            val defaults = listOf(
                Category(name = "Food", sortOrder = 0),
                Category(name = "Snacks", sortOrder = 1),
                Category(name = "Weed", sortOrder = 2),
                Category(name = "Petrol (MG5)", sortOrder = 3),
                Category(name = "Petrol (Honda Click)", sortOrder = 4),
                Category(name = "Pocket money (Sam)", sortOrder = 5),
                Category(name = "Pocket money (Ollie)", sortOrder = 6),
                Category(name = "Transport", sortOrder = 7),
                Category(name = "Entertainment", sortOrder = 8),
                Category(name = "Other", sortOrder = 9)
            )
            insertAll(defaults)
        }
    }

    suspend fun exportCategories(): List<Category> {
        return categoryDao.getAllSnapshot()
    }

    suspend fun importCategories(categories: List<Category>) {
        // Clear and re-insert atomically so a failure cannot leave an empty table
        categoryDao.replaceAll(categories)
    }
}
