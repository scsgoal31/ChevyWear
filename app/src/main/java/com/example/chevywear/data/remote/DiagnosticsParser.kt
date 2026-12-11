package com.example.chevywear.data.remote

import com.example.chevywear.data.remote.dto.DiagnosticsDataDto
import com.example.chevywear.domain.model.TirePressures
import com.example.chevywear.domain.model.TireReading
import com.example.chevywear.domain.model.VehicleStatus
import kotlin.math.roundToInt

/**
 * Extracts key Silverado telemetry readings (fuel, oil life, tire pressures, odometer)
 * leniently from the OnStar `/api/diagnostics` response payload.
 */
object DiagnosticsParser {

    private const val KPA_TO_PSI = 0.1450377377
    private const val BAR_TO_PSI = 14.50377377
    private const val KM_TO_MILES = 0.6213711922

    private data class FlatElement(
        val key: String,
        val displayKey: String,
        val value: String?,
        val uom: String?,
        val status: String?,
        val statusColor: String?,
        val cts: String?,
    )

    fun parse(data: DiagnosticsDataDto?): VehicleStatus {
        if (data == null) return VehicleStatus()

        val elements = buildList {
            for (category in data.diagnostics) {
                if (!category.value.isNullOrBlank()) {
                    add(
                        FlatElement(
                            key = normalizeKey(category.name),
                            displayKey = normalizeKey(category.displayName),
                            value = category.value,
                            uom = category.uom,
                            status = category.status,
                            statusColor = category.statusColor,
                            cts = category.cts,
                        )
                    )
                }
                for (el in category.diagnosticElements) {
                    add(
                        FlatElement(
                            key = normalizeKey(el.name),
                            displayKey = normalizeKey(el.displayName),
                            value = el.value,
                            uom = el.uom,
                            status = el.status,
                            statusColor = el.statusColor,
                            cts = el.cts ?: category.cts,
                        )
                    )
                }
            }
        }

        val fuelLevel = findElement(
            elements,
            exactKeys = setOf("FUEL LEVEL", "FUEL_LEVEL", "FUEL"),
            containsKeys = listOf("FUEL LEVEL"),
        )?.value?.toDoubleOrNull()?.roundToInt()?.coerceIn(0, 100)

        val fuelRangeEl = findElement(
            elements,
            exactKeys = setOf("FUEL RANGE", "FUEL_RANGE", "FUEL TOTAL RANGE", "ESTIMATED FUEL RANGE"),
            containsKeys = listOf("FUEL RANGE"),
        )
        val fuelRangeMiles = fuelRangeEl?.let { parseDistanceMiles(it.value, it.uom)?.roundToInt() }

        val oilLife = findElement(
            elements,
            exactKeys = setOf("OIL LIFE", "OIL_LIFE", "ENGINE OIL LIFE", "REMAINING OIL LIFE"),
            containsKeys = listOf("OIL LIFE"),
        )?.value?.toDoubleOrNull()?.roundToInt()?.coerceIn(0, 100)

        val odometerEl = findElement(
            elements,
            exactKeys = setOf("ODOMETER", "ODOMETER READING"),
            containsKeys = listOf("ODOMETER"),
        )
        val odometerMiles = odometerEl?.let { parseDistanceMiles(it.value, it.uom) }

        val tirePressures = TirePressures(
            frontLeft = findTire(elements, "LF", "LEFT FRONT", "FRONT LEFT"),
            frontRight = findTire(elements, "RF", "RIGHT FRONT", "FRONT RIGHT"),
            rearLeft = findTire(elements, "LR", "LEFT REAR", "REAR LEFT"),
            rearRight = findTire(elements, "RR", "RIGHT REAR", "REAR RIGHT"),
        )

        val latestTimestamp = data.cts
            ?: elements.mapNotNull { it.cts }.maxOrNull()

        return VehicleStatus(
            fuelLevelPercent = fuelLevel,
            fuelRangeMiles = fuelRangeMiles,
            oilLifePercent = oilLife,
            odometerMiles = odometerMiles,
            tirePressures = tirePressures,
            overallStatus = data.status,
            updatedAtIso = latestTimestamp,
        )
    }

    private fun findTire(
        elements: List<FlatElement>,
        shortCode: String,
        longVariantA: String,
        longVariantB: String,
    ): TireReading? {
        val exactKeys = setOf(
            "TIRE PRESSURE $shortCode",
            "TIRE_PRESSURE_$shortCode",
            "$shortCode TIRE PRESSURE",
            "TIRE PRESSURE $longVariantA",
            "TIRE PRESSURE $longVariantB",
            "$longVariantA TIRE PRESSURE",
            "$longVariantB TIRE PRESSURE",
        )
        val element = findElement(
            elements,
            exactKeys = exactKeys,
            containsKeys = listOf("TIRE PRESSURE $shortCode", "$longVariantA TIRE", "$longVariantB TIRE"),
        ) ?: return null

        val psi = parsePressurePsi(element.value, element.uom)
        return TireReading(
            pressurePsi = psi,
            status = element.status,
            statusColor = element.statusColor,
        )
    }

    private fun findElement(
        elements: List<FlatElement>,
        exactKeys: Set<String>,
        containsKeys: List<String>,
    ): FlatElement? {
        val normalizedExact = exactKeys.map(::normalizeKey).toSet()
        elements.firstOrNull { it.key in normalizedExact || it.displayKey in normalizedExact }
            ?.let { return it }

        val normalizedContains = containsKeys.map(::normalizeKey)
        return elements.firstOrNull { el ->
            normalizedContains.any { needle ->
                needle.isNotEmpty() && (el.key.contains(needle) || el.displayKey.contains(needle))
            }
        }
    }

    private fun parsePressurePsi(rawValue: String?, rawUom: String?): Double? {
        val numeric = rawValue?.trim()?.toDoubleOrNull() ?: return null
        return when (normalizeKey(rawUom)) {
            "KPA", "KILOPASCALS", "KILOPASCAL" -> numeric * KPA_TO_PSI
            "BAR" -> numeric * BAR_TO_PSI
            else -> numeric
        }
    }

    private fun parseDistanceMiles(rawValue: String?, rawUom: String?): Double? {
        val numeric = rawValue?.trim()?.toDoubleOrNull() ?: return null
        return when (normalizeKey(rawUom)) {
            "KM", "KMS", "KILOMETER", "KILOMETERS", "KILOMETRE", "KILOMETRES" -> numeric * KM_TO_MILES
            else -> numeric
        }
    }

    private fun normalizeKey(raw: String?): String =
        raw.orEmpty()
            .uppercase()
            .replace('_', ' ')
            .replace('-', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
}
