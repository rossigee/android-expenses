package com.expenses.data.model

/** A usual item bought from a vendor, offered as a quick selection. */
data class VendorUsualItem(
    val name: String,
    val amount: Double,
    val category: String?
)

/**
 * A vendor synced from the Odoo vendor directory, with its coordinates,
 * last-used expense category and usual items.
 *
 * [items] is null when the cached JSON predates the field; read
 * [usualItems] instead.
 */
data class VendorDirectoryEntry(
    val id: Long,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val category: String?,
    val items: List<VendorUsualItem>? = null
) {
    val usualItems: List<VendorUsualItem> get() = items.orEmpty()
}
