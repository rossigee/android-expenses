package com.expenses.data.repository

import com.expenses.data.model.VendorDirectoryEntry
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Pure matching helpers for the vendor directory. */
object VendorMatcher {

    /** Great-circle distance between two coordinates in metres. */
    fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return r * 2 * atan2(sqrt(a), sqrt(1 - a))
    }

    /** Vendors within [radiusMeters] of the position, nearest first. */
    fun nearest(
        vendors: List<VendorDirectoryEntry>,
        latitude: Double,
        longitude: Double,
        radiusMeters: Double = 200.0,
        limit: Int = 3
    ): List<Pair<VendorDirectoryEntry, Double>> =
        vendors
            .map { it to distanceMeters(latitude, longitude, it.latitude, it.longitude) }
            .filter { it.second <= radiusMeters }
            .sortedBy { it.second }
            .take(limit)
}
