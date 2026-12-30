package com.expenses.presentation.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class AmountToInputTest {

    @Test
    fun `whole amounts lose the decimal point`() {
        assertEquals("12", amountToInput(12.0))
        assertEquals("100", amountToInput(100.0))
    }

    @Test
    fun `fractional amounts keep their digits`() {
        assertEquals("12.5", amountToInput(12.5))
        assertEquals("0.75", amountToInput(0.75))
    }

    @Test
    fun `the prefill still parses back to the same amount`() {
        // The field is read with toDoubleOrNull on save.
        for (amount in listOf(12.0, 12.5, 334.0, 0.75)) {
            assertEquals(amount, amountToInput(amount).toDouble(), 0.0)
        }
    }
}
