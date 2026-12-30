package com.expenses.data.repository

import com.expenses.data.local.entity.Category
import com.expenses.data.local.entity.PaymentMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryEntityTest {

    @Test
    fun category_withRequiredFields_hasValidDefaults() {
        val category = Category(name = "Food", sortOrder = 1)

        assertNotNull(category.id)
        assertEquals("Food", category.name)
        assertEquals(1, category.sortOrder)
        assertTrue(category.isActive)
    }

    @Test
    fun category_copyWith_updatesFields() {
        val original = Category(name = "Food", sortOrder = 1, isActive = true)
        
        val updated = original.copy(name = "Updated Food", isActive = false)

        assertEquals("Updated Food", updated.name)
        assertEquals(1, updated.sortOrder)
        assertFalse(updated.isActive)
        assertEquals(original.id, updated.id)
    }

    @Test
    fun category_inactive_notAffectedInQueries() {
        val active = Category(name = "Active", sortOrder = 1, isActive = true)
        val inactive = Category(name = "Inactive", sortOrder = 2, isActive = false)

        assertTrue(active.isActive)
        assertFalse(inactive.isActive)
    }
}

class PaymentMethodEntityTest {

    @Test
    fun paymentMethod_withRequiredFields_hasValidDefaults() {
        val method = PaymentMethod(name = "Credit Card", sortOrder = 1)

        assertNotNull(method.id)
        assertEquals("Credit Card", method.name)
        assertEquals(1, method.sortOrder)
        assertTrue(method.isActive)
    }

    @Test
    fun paymentMethod_copyWith_updatesFields() {
        val original = PaymentMethod(name = "Cash", sortOrder = 1, isActive = true)
        
        val updated = original.copy(name = "Updated Cash", isActive = false)

        assertEquals("Updated Cash", updated.name)
        assertEquals(1, updated.sortOrder)
        assertFalse(updated.isActive)
        assertEquals(original.id, updated.id)
    }

    @Test
    fun paymentMethod_commonPaymentMethods_sortedCorrectly() {
        val cash = PaymentMethod(name = "Cash", sortOrder = 1)
        val card = PaymentMethod(name = "Credit Card", sortOrder = 2)
        val digital = PaymentMethod(name = "Digital Wallet", sortOrder = 3)

        assertTrue(cash.sortOrder < card.sortOrder)
        assertTrue(card.sortOrder < digital.sortOrder)
    }
}
