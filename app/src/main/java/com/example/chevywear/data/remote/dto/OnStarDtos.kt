package com.example.chevywear.data.remote.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
class EmptyRequest

@Serializable
data class LockRequest(
    val delay: Int = 0,
)

@Serializable
data class AlertRequest(
    val action: List<String> = listOf("Honk", "Flash"),
    val delay: Int = 0,
    val duration: Int = 1,
    val override: List<String> = listOf("DoorOpen", "IgnitionOn"),
)

@Serializable
data class FlashLightsRequest(
    val delay: Int = 0,
    val duration: Int = 1,
    val override: List<String> = listOf("DoorOpen", "IgnitionOn"),
)

@Serializable
data class HealthResponse(
    val status: String? = null,
)

@Serializable
data class ActionCommandResponse(
    val status: String? = null,
    val response: ActionResponseEnvelope? = null,
) {
    val isSuccess: Boolean
        get() = status.equals("success", ignoreCase = true)
}

@Serializable
data class ActionResponseEnvelope(
    val status: Int? = null,
    val statusText: String? = null,
    val data: JsonElement? = null,
)

@Serializable
data class DiagnosticsResponse(
    val status: String? = null,
    val response: DiagnosticsEnvelope? = null,
)

@Serializable
data class DiagnosticsEnvelope(
    val data: DiagnosticsDataDto? = null,
)

@Serializable
data class DiagnosticsDataDto(
    val name: String? = null,
    val displayName: String? = null,
    val description: String? = null,
    val status: String? = null,
    val statusColor: String? = null,
    val recommendedAction: String? = null,
    val recommendedLiveProbe: Boolean? = null,
    val cts: String? = null,
    val diagnostics: List<DiagnosticCategoryDto> = emptyList(),
)

@Serializable
data class DiagnosticCategoryDto(
    val name: String? = null,
    val displayName: String? = null,
    val description: String? = null,
    val status: String? = null,
    val statusColor: String? = null,
    val value: String? = null,
    val uom: String? = null,
    val cts: String? = null,
    val recommendedAction: String? = null,
    val diagnosticElements: List<DiagnosticElementDto> = emptyList(),
)

@Serializable
data class DiagnosticElementDto(
    val name: String? = null,
    val displayName: String? = null,
    val description: String? = null,
    val status: String? = null,
    val statusColor: String? = null,
    val value: String? = null,
    val uom: String? = null,
    val cts: String? = null,
)

@Serializable
data class LocationResponse(
    val status: String? = null,
    val response: LocationEnvelope? = null,
)

@Serializable
data class LocationEnvelope(
    val data: LocationDataDto? = null,
)

@Serializable
data class LocationDataDto(
    val vehicle: LocationVehicleDto? = null,
    val telemetry: LocationTelemetryDto? = null,
)

@Serializable
data class LocationVehicleDto(
    val vin: String? = null,
    val squishVin: String? = null,
)

@Serializable
data class LocationTelemetryDto(
    val occurredTs: String? = null,
    val processingTs: String? = null,
    val data: LocationTelemetryDataDto? = null,
)

@Serializable
data class LocationTelemetryDataDto(
    val position: LocationPositionDto? = null,
    val velocity: LocationVelocityDto? = null,
)

@Serializable
data class LocationPositionDto(
    val lat: Double? = null,
    val lng: Double? = null,
    val elv: Double? = null,
    val geohash: String? = null,
)

@Serializable
data class LocationVelocityDto(
    val spdInKph: Double? = null,
    val dir: Int? = null,
)

@Serializable
data class VehiclesResponse(
    val data: VehiclesDataDto? = null,
)

@Serializable
data class VehiclesDataDto(
    val vehicles: List<VehicleInfoDto> = emptyList(),
)

@Serializable
data class VehicleInfoDto(
    val vin: String? = null,
    val vehicleId: String? = null,
    val make: String? = null,
    val model: String? = null,
    val year: String? = null,
    val nickName: String? = null,
    val onstarCapable: Boolean? = null,
)

@Serializable
data class ApiErrorResponse(
    val error: String? = null,
    val details: JsonElement? = null,
)
