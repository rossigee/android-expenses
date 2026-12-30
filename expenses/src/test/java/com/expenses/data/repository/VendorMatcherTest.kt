package com.expenses.data.repository

import com.expenses.data.model.VendorDirectoryEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VendorMatcherTest {

    private fun vendor(id: Long, lat: Double, lon: Double) =
        VendorDirectoryEntry(id, "Vendor $id", lat, lon, null)

    @Test
    fun distanceIsZeroForSamePoint() {
        assertEquals(0.0, VendorMatcher.distanceMeters(13.75, 100.5, 13.75, 100.5), 0.001)
    }

    @Test
    fun distanceIsRoughlyCorrect() {
        // ~1.1 km per 0.01 degree of latitude
        val d = VendorMatcher.distanceMeters(13.7500, 100.5000, 13.7600, 100.5000)
        assertTrue("expected about 1112 m, got $d", d in 1100.0..1125.0)
    }

    @Test
    fun nearestFiltersByRadiusAndSorts() {
        val vendors = listOf(
            vendor(1, 13.7505, 100.5000), // ~55 m
            vendor(2, 13.7510, 100.5000), // ~111 m
            vendor(3, 13.7600, 100.5000), // ~1112 m - outside 200 m
        )
        val nearest = VendorMatcher.nearest(vendors, 13.75, 100.5)
        assertEquals(listOf(1L, 2L), nearest.map { it.first.id })
        assertTrue(nearest[0].second < nearest[1].second)
    }

    @Test
    fun nearestHonoursLimit() {
        val vendors = (1..5).map { vendor(it.toLong(), 13.75 + it * 0.0001, 100.5) }
        assertEquals(2, VendorMatcher.nearest(vendors, 13.75, 100.5, limit = 2).size)
    }

    @Test
    fun emptyDirectoryHasNoMatches() {
        assertTrue(VendorMatcher.nearest(emptyList(), 13.75, 100.5).isEmpty())
    }
}
