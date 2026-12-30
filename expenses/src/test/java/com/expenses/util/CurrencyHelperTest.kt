package com.expenses.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CurrencyHelperTest {

    @Test
    fun formatCurrency_withValidUsd_returnsFormattedString() {
        val result = CurrencyHelper.formatCurrency(10.0, "USD")
        assertTrue(result.contains("10"))
        assertTrue(result.contains("$"))
    }

    @Test
    fun formatCurrency_withValidThb_returnsFormattedString() {
        val result = CurrencyHelper.formatCurrency(100.0, "THB")
        assertTrue(result.contains("100"))
    }

    @Test
    fun formatCurrency_withZeroAmount_returnsZeroFormatted() {
        val result = CurrencyHelper.formatCurrency(0.0, "USD")
        assertTrue(result.contains("0"))
    }

    @Test
    fun formatCurrency_withNegativeAmount_returnsNegativeFormatted() {
        val result = CurrencyHelper.formatCurrency(-50.0, "USD")
        assertTrue(result.contains("50"))
    }

    @Test
    fun formatCurrency_withInvalidCurrencyCode_returnsFallbackFormat() {
        val result = CurrencyHelper.formatCurrency(25.0, "INVALID")
        assertEquals("INVALID 25.00", result)
    }

    @Test
    fun getCommonCurrencies_returnsNonEmptyList() {
        val currencies = CurrencyHelper.getCommonCurrencies()
        assertTrue(currencies.isNotEmpty())
        assertTrue(currencies.size >= 10)
    }

    @Test
    fun getCommonCurrencies_containsExpectedCurrencies() {
        val currencies = CurrencyHelper.getCommonCurrencies()
        val codes = currencies.map { it.first }
        
        assertTrue(codes.contains("THB"))
        assertTrue(codes.contains("USD"))
        assertTrue(codes.contains("EUR"))
    }

    @Test
    fun getCurrencySymbol_withValidCode_returnsSymbol() {
        val symbol = CurrencyHelper.getCurrencySymbol("USD")
        assertEquals("$", symbol)
    }

    @Test
    fun getCurrencySymbol_withInvalidCode_returnsCode() {
        val result = CurrencyHelper.getCurrencySymbol("XYZ")
        assertEquals("XYZ", result)
    }

    @Test
    fun getCurrencySymbol_withThb_returnsSymbolOrCode() {
        val symbol = CurrencyHelper.getCurrencySymbol("THB")
        assertTrue("THB symbol should be ฿ or THB", symbol == "฿" || symbol == "THB")
    }
}
