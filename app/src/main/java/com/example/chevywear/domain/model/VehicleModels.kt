package com.example.chevywear.domain.model

import kotlinx.serialization.Serializable
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Error(
        val message: String,
        val httpCode: Int? = null,
        val cause: Throwable? = null,
    ) : ApiResult<Nothing>
}

data class BackendSettings(
    val baseUrl: String,
    val apiKey: String,
) {
    val normalizedBaseUrl: String
        get() = normalizeBackendBaseUrl(baseUrl)

    val parsedHttpUrl: HttpUrl?
        get() = normalizedBaseUrl.toHttpUrlOrNull()

    val isUrlValid: Boolean
        get() = parsedHttpUrl != null

    val hasToken: Boolean
        get() = apiKey.isNotBlank()

    val maskedToken: String
        get() {
            val trimmed = apiKey.trim()
            return when {
                trimmed.isEmpty() -> ""
                trimmed.length <= 8 -> "••••"
                else -> "${trimmed.take(4)}••••${trimmed.takeLast(4)}"
            }
        }
}

/**
 * Normalizes a user-entered backend URL so Retrofit paths like `health` and `api/diagnostics`
 * resolve cleanly:
 * - Trims whitespace
 * - Prepends `https://` if no scheme is given (fixes accidental single-slash `https:/...` too)
 * - Strips trailing slashes and any accidental trailing `/api` suffix
 */
fun normalizeBackendBaseUrl(raw: String): String {
    var value = raw.trim()
    if (value.isEmpty()) return ""

    // Repair accidental single-slash scheme such as "https:/host"
    if (value.startsWith("https:/", ignoreCase = true) && !value.startsWith("https://", ignoreCase = true)) {
        value = "https://" + value.removePrefix("https:/").removePrefix("HTTPS:/")
    } else if (value.startsWith("http:/", ignoreCase = true) && !value.startsWith("http://", ignoreCase = true)) {
        value = "http://" + value.removePrefix("http:/").removePrefix("HTTP:/")
    } else if (!value.contains("://")) {
        value = "https://$value"
    }

    value = value.trimEnd('/')
    if (value.endsWith("/api", ignoreCase = true)) {
        value = value.dropLast(4).trimEnd('/')
    }
    return value
}

@Serializable
data class TireReading(
    val pressurePsi: Double?,
    val status: String? = null,
    val statusColor: String? = null,
)

@Serializable
data class TirePressures(
    val frontLeft: TireReading? = null,
    val frontRight: TireReading? = null,
    val rearLeft: TireReading? = null,
    val rearRight: TireReading? = null,
)

@Serializable
data class VehicleStatus(
    val fuelLevelPercent: Int? = null,
    val fuelRangeMiles: Int? = null,
    val oilLifePercent: Int? = null,
    val odometerMiles: Double? = null,
    val tirePressures: TirePressures = TirePressures(),
    val overallStatus: String? = null,
    val updatedAtIso: String? = null,
)

data class CachedVehicleState(
    val status: VehicleStatus? = null,
    val fetchedAtEpochMillis: Long? = null,
    val remoteStartActive: Boolean = false,
    val alertActive: Boolean = false,
    val lastCommandMessage: String? = null,
    val lastCommandAtEpochMillis: Long? = null,
    val pendingWidgetAction: String? = null,
    val lastWidgetStatus: String? = null,
)

data class VehicleLocation(
    val latitude: Double,
    val longitude: Double,
    val elevationMeters: Double? = null,
    val speedKph: Double? = null,
    val headingDegrees: Int? = null,
    val occurredAtIso: String? = null,
)

data class VehicleSummary(
    val vin: String,
    val year: String? = null,
    val make: String? = null,
    val model: String? = null,
    val nickName: String? = null,
) {
    val displayLabel: String
        get() = nickName?.takeIf { it.isNotBlank() }
            ?: listOfNotNull(year, make, model).joinToString(" ").ifBlank { vin }
}

data class ConnectionTestResult(
    val serverReachable: Boolean,
    val authVerified: Boolean,
    val vehicleLabel: String? = null,
    val message: String,
)
