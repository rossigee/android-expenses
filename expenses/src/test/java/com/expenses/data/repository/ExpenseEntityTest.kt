package com.expenses.data.repository

import com.expenses.data.local.entity.Expense
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpenseEntityTest {

    @Test
    fun expense_withDefaultValues_hasValidDefaults() {
        val expense = Expense(amount = 100.0, paymentMethod = "CASH")

        assertNotNull(expense.id)
        assertEquals(100.0, expense.amount, 0.001)
        assertEquals("USD", expense.currency)
        assertEquals("CASH", expense.paymentMethod)
        assertFalse(expense.isSynced)
        assertEquals(0, expense.syncAttempts)
        assertNull(expense.category)
        assertNull(expense.merchant)
        assertNull(expense.receiptPhotoPath)
    }

    @Test
    fun expense_withAllFields_setCorrectly() {
        val timestamp = System.currentTimeMillis()
        val expense = Expense(
            id = "test-id-123",
            amount = 250.50,
            currency = "THB",
            timestamp = timestamp,
            category = "Food",
            merchant = "7-Eleven",
            paymentMethod = "CARD",
            description = "Lunch",
            latitude = 13.7563,
            longitude = 100.5018,
            locationAddress = "Bangkok, Thailand",
            receiptPhotoPath = "/path/to/receipt.jpg",
            receiptObjectStoreUri = "https://minio.example.com/bucket/receipt.jpg",
            isSynced = true,
            createdAt = timestamp,
            syncedAt = timestamp + 1000,
            syncAttempts = 1,
            lastSyncError = null
        )

        assertEquals("test-id-123", expense.id)
        assertEquals(250.50, expense.amount, 0.001)
        assertEquals("THB", expense.currency)
        assertEquals("Food", expense.category)
        assertEquals("7-Eleven", expense.merchant)
        assertEquals("CARD", expense.paymentMethod)
        assertEquals("Lunch", expense.description)
        assertEquals(13.7563, expense.latitude!!, 0.001)
        assertEquals(100.5018, expense.longitude!!, 0.001)
        assertEquals("Bangkok, Thailand", expense.locationAddress)
        assertEquals("/path/to/receipt.jpg", expense.receiptPhotoPath)
        assertEquals("https://minio.example.com/bucket/receipt.jpg", expense.receiptObjectStoreUri)
        assertTrue(expense.isSynced)
        assertEquals(timestamp + 1000, expense.syncedAt)
        assertEquals(1, expense.syncAttempts)
        assertNull(expense.lastSyncError)
    }

    @Test
    fun expense_copyWith_syncStatusChanges() {
        val original = Expense(amount = 100.0, paymentMethod = "CASH", isSynced = false)
        
        val synced = original.copy(
            isSynced = true,
            syncedAt = System.currentTimeMillis()
        )

        assertEquals(original.id, synced.id)
        assertEquals(original.amount, synced.amount, 0.001)
        assertFalse(original.isSynced)
        assertTrue(synced.isSynced)
        assertNotNull(synced.syncedAt)
    }

    @Test
    fun expense_copyWith_incrementsSyncAttempts() {
        val original = Expense(amount = 100.0, paymentMethod = "CASH", syncAttempts = 0)
        
        val withError = original.copy(
            syncAttempts = original.syncAttempts + 1,
            lastSyncError = "Connection timeout"
        )

        assertEquals(1, withError.syncAttempts)
        assertEquals("Connection timeout", withError.lastSyncError)
    }

    @Test
    fun expense_hasLocation_returnsTrueWhenCoordinatesPresent() {
        val withLocation = Expense(
            amount = 100.0,
            paymentMethod = "CASH",
            latitude = 13.7563,
            longitude = 100.5018
        )

        val withoutLocation = Expense(
            amount = 100.0,
            paymentMethod = "CASH"
        )

        assertTrue(withLocation.latitude != null && withLocation.longitude != null)
        assertFalse(withoutLocation.latitude != null && withoutLocation.longitude != null)
    }

    @Test
    fun expense_uuidIsUnique_perCall() {
        val expense1 = Expense(amount = 100.0, paymentMethod = "CASH")
        val expense2 = Expense(amount = 200.0, paymentMethod = "CARD")

        assertNotNull(expense1.id)
        assertNotNull(expense2.id)
        assertTrue(expense1.id != expense2.id)
    }
}
