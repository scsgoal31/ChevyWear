package com.example.chevywear.complication

import com.example.chevywear.domain.model.VehicleStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FuelComplicationFormatterTest {

    @Test
    fun `shouldRefreshCache refreshes when missing or stale and skips when fresh`() {
        val now = 1_700_000_000_000L
        assertTrue(FuelComplicationFormatter.shouldRefreshCache(null, now))
        assertFalse(
            FuelComplicationFormatter.shouldRefreshCache(
                fetchedAtEpochMillis = now - (10 * 60 * 1_000L),
                nowEpochMillis = now,
            )
        )
        assertTrue(
            FuelComplicationFormatter.shouldRefreshCache(
                fetchedAtEpochMillis = now - (30 * 60 * 1_000L),
                nowEpochMillis = now,
            )
        )
    }

    @Test
    fun `formats short text, long text, and ranged value cleanly`() {
        assertEquals("74%", FuelComplicationFormatter.formatShortText(74))
        assertEquals("100%", FuelComplicationFormatter.formatShortText(120))
        assertEquals("--", FuelComplicationFormatter.formatShortText(null))

        assertEquals(
            "Fuel 74% • 280 mi",
            FuelComplicationFormatter.formatLongText(
                VehicleStatus(fuelLevelPercent = 74, fuelRangeMiles = 280)
            ),
        )
        assertEquals(
            "Fuel 74%",
            FuelComplicationFormatter.formatLongText(
                VehicleStatus(fuelLevelPercent = 74, fuelRangeMiles = null)
            ),
        )
        assertEquals("Fuel --", FuelComplicationFormatter.formatLongText(null))

        assertEquals(74f, FuelComplicationFormatter.rangedValue(74), 0.001f)
        assertEquals(0f, FuelComplicationFormatter.rangedValue(null), 0.001f)
        assertEquals(100f, FuelComplicationFormatter.rangedValue(150), 0.001f)
    }
}
