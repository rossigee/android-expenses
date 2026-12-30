package com.expenses.util

import java.text.NumberFormat
import java.util.*

object CurrencyHelper {
    /**
     * Format an amount with the specified currency code
     * @param amount The amount to format
     * @param currencyCode ISO 4217 currency code (e.g., "THB", "USD", "EUR")
     * @return Formatted currency string with proper symbol and locale formatting
     */
    fun formatCurrency(amount: Double, currencyCode: String): String {
        return try {
            val format = NumberFormat.getCurrencyInstance()
            format.currency = Currency.getInstance(currencyCode)
            format.format(amount)
        } catch (e: IllegalArgumentException) {
            // Fallback if currency code is invalid
            "$currencyCode ${String.format("%.2f", amount)}"
        }
    }

    /**
     * Get list of commonly used currencies
     * @return List of pairs (currency code, currency display name)
     */
    fun getCommonCurrencies(): List<Pair<String, String>> {
        return listOf(
            "THB" to "Thai Baht (฿)",
            "USD" to "US Dollar ($)",
            "EUR" to "Euro (€)",
            "GBP" to "British Pound (£)",
            "JPY" to "Japanese Yen (¥)",
            "CNY" to "Chinese Yuan (¥)",
            "AUD" to "Australian Dollar (A$)",
            "CAD" to "Canadian Dollar (C$)",
            "SGD" to "Singapore Dollar (S$)",
            "HKD" to "Hong Kong Dollar (HK$)",
            "INR" to "Indian Rupee (₹)",
            "KRW" to "South Korean Won (₩)",
            "MYR" to "Malaysian Ringgit (RM)",
            "PHP" to "Philippine Peso (₱)",
            "VND" to "Vietnamese Dong (₫)"
        )
    }

    /**
     * Get currency symbol for a given currency code
     * @param currencyCode ISO 4217 currency code
     * @return Currency symbol or the code itself if symbol not found
     */
    fun getCurrencySymbol(currencyCode: String): String {
        return try {
            Currency.getInstance(currencyCode).symbol
        } catch (e: IllegalArgumentException) {
            currencyCode
        }
    }
}
