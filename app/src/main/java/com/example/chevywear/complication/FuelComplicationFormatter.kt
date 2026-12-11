package com.example.chevywear.complication

import com.example.chevywear.domain.model.VehicleStatus

object FuelComplicationFormatter {

    const val STALE_THRESHOLD_MILLIS: Long = 25 * 60 * 1_000L

    fun shouldRefreshCache(
        fetchedAtEpochMillis: Long?,
        nowEpochMillis: Long,
        staleThresholdMillis: Long = STALE_THRESHOLD_MILLIS,
    ): Boolean {
        if (fetchedAtEpochMillis == null) return true
        return (nowEpochMillis - fetchedAtEpochMillis) >= staleThresholdMillis
    }

    fun formatShortText(fuelLevelPercent: Int?): String =
        fuelLevelPercent?.coerceIn(0, 100)?.let { "$it%" } ?: "--"

    fun formatLongText(status: VehicleStatus?): String {
        val pct = status?.fuelLevelPercent?.coerceIn(0, 100)
        val range = status?.fuelRangeMiles
        return when {
            pct != null && range != null -> "Fuel $pct% • $range mi"
            pct != null -> "Fuel $pct%"
            else -> "Fuel --"
        }
    }

    fun rangedValue(fuelLevelPercent: Int?): Float =
        (fuelLevelPercent ?: 0).coerceIn(0, 100).toFloat()
}
