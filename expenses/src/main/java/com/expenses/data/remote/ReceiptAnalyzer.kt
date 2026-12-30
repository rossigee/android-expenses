package com.expenses.data.remote

/**
 * Extensible receipt-analysis step sitting between "photo attached" and the
 * rest of the add-expense workflow.
 *
 * The eventual implementation will call the LocalAI vision endpoint to read
 * vendor / amount / category off the receipt. For now the no-op leaves the
 * workflow manual.
 */
data class ReceiptAnalysis(
    val vendor: String? = null,
    val amount: Double? = null,
    val category: String? = null,
    val documentType: String? = null,
    val confidence: Double = 0.0
)

interface ReceiptAnalyzer {
    suspend fun analyze(photoUri: String): ReceiptAnalysis?
}

class NoOpReceiptAnalyzer @javax.inject.Inject constructor() : ReceiptAnalyzer {
    override suspend fun analyze(photoUri: String): ReceiptAnalysis? = null
}
