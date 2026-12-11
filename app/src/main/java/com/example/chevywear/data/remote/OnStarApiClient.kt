package com.example.chevywear.data.remote

import com.example.chevywear.data.remote.dto.ActionCommandResponse
import com.example.chevywear.data.remote.dto.AlertRequest
import com.example.chevywear.data.remote.dto.ApiErrorResponse
import com.example.chevywear.data.remote.dto.FlashLightsRequest
import com.example.chevywear.data.remote.dto.LockRequest
import com.example.chevywear.domain.model.ApiResult
import com.example.chevywear.domain.model.ConnectionTestResult
import com.example.chevywear.domain.model.VehicleLocation
import com.example.chevywear.domain.model.VehicleStatus
import com.example.chevywear.domain.model.VehicleSummary
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

class OnStarApiClient(
    private val configProvider: BackendConfigProvider,
    connectTimeoutSeconds: Long = DEFAULT_CONNECT_TIMEOUT_SECONDS,
    readTimeoutSeconds: Long = DEFAULT_READ_TIMEOUT_SECONDS,
    callTimeoutSeconds: Long = DEFAULT_CALL_TIMEOUT_SECONDS,
    okHttpClientBuilder: OkHttpClient.Builder = OkHttpClient.Builder(),
) {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
        encodeDefaults = true
    }

    private val okHttpClient: OkHttpClient = okHttpClientBuilder
        .addInterceptor(DynamicBaseUrlInterceptor(configProvider))
        .addInterceptor(AuthInterceptor(configProvider))
        .connectTimeout(connectTimeoutSeconds, TimeUnit.SECONDS)
        .writeTimeout(connectTimeoutSeconds, TimeUnit.SECONDS)
        .readTimeout(readTimeoutSeconds, TimeUnit.SECONDS)
        .callTimeout(callTimeoutSeconds, TimeUnit.SECONDS)
        .build()

    private val api: OnStarRetrofitApi = Retrofit.Builder()
        .baseUrl(PLACEHOLDER_BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(json.asConverterFactory(JSON_MEDIA_TYPE.toMediaType()))
        .build()
        .create(OnStarRetrofitApi::class.java)

    suspend fun checkHealth(): ApiResult<Boolean> = executeRequest(
        call = { api.health() },
        transform = { body ->
            if (body?.status.equals("ok", ignoreCase = true)) {
                ApiResult.Success(true)
            } else {
                ApiResult.Error("Unexpected health response: ${body?.status ?: "empty"}")
            }
        },
    )

    suspend fun getVehicles(): ApiResult<List<VehicleSummary>> = executeRequest(
        call = { api.vehicles() },
        transform = { body ->
            val vehicles = body?.data?.vehicles.orEmpty().mapNotNull { dto ->
                val vin = dto.vin?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                VehicleSummary(
                    vin = vin,
                    year = dto.year,
                    make = dto.make,
                    model = dto.model,
                    nickName = dto.nickName,
                )
            }
            ApiResult.Success(vehicles)
        },
    )

    /**
     * Checks server reachability via `GET /health`, and if a bearer token is configured,
     * verifies authentication against `GET /api/vehicles` (read-only metadata; does not wake the truck).
     */
    suspend fun verifyConnection(): ConnectionTestResult {
        val settings = configProvider.currentSettings()
        if (!settings.isUrlValid) {
            return ConnectionTestResult(
                serverReachable = false,
                authVerified = false,
                message = "Invalid backend URL",
            )
        }

        when (val healthResult = checkHealth()) {
            is ApiResult.Error -> {
                return ConnectionTestResult(
                    serverReachable = false,
                    authVerified = false,
                    message = healthResult.message,
                )
            }
            is ApiResult.Success -> Unit
        }

        if (!settings.hasToken) {
            return ConnectionTestResult(
                serverReachable = true,
                authVerified = false,
                message = "Server OK • Token missing",
            )
        }

        return when (val vehiclesResult = getVehicles()) {
            is ApiResult.Success -> {
                val label = vehiclesResult.data.firstOrNull()?.displayLabel
                ConnectionTestResult(
                    serverReachable = true,
                    authVerified = true,
                    vehicleLabel = label,
                    message = if (label != null) "Connected • $label" else "Connected & authorized",
                )
            }
            is ApiResult.Error -> {
                val detail = if (vehiclesResult.httpCode == 401) {
                    "Server OK • Invalid token (401)"
                } else {
                    "Server OK • ${vehiclesResult.message}"
                }
                ConnectionTestResult(
                    serverReachable = true,
                    authVerified = false,
                    message = detail,
                )
            }
        }
    }

    suspend fun getDiagnostics(): ApiResult<VehicleStatus> = executeRequest(
        call = { api.diagnostics() },
        transform = { body ->
            if (body?.status.equals("success", ignoreCase = true)) {
                ApiResult.Success(DiagnosticsParser.parse(body?.response?.data))
            } else {
                ApiResult.Error("Diagnostics failed: ${body?.status ?: "empty response"}")
            }
        },
    )

    suspend fun getLocation(): ApiResult<VehicleLocation> = executeRequest(
        call = { api.location() },
        transform = { body ->
            val telemetry = body?.response?.data?.telemetry
            val pos = telemetry?.data?.position
            val vel = telemetry?.data?.velocity
            if (body?.status.equals("success", ignoreCase = true) && pos?.lat != null && pos.lng != null) {
                ApiResult.Success(
                    VehicleLocation(
                        latitude = pos.lat,
                        longitude = pos.lng,
                        elevationMeters = pos.elv,
                        speedKph = vel?.spdInKph,
                        headingDegrees = vel?.dir,
                        occurredAtIso = telemetry.occurredTs,
                    )
                )
            } else {
                ApiResult.Error("Location unavailable")
            }
        },
    )

    suspend fun remoteStart(): ApiResult<Unit> = executeCommand { api.start() }

    suspend fun cancelRemoteStart(): ApiResult<Unit> = executeCommand { api.cancelStart() }

    suspend fun lock(delayMinutes: Int = 0): ApiResult<Unit> =
        executeCommand { api.lock(LockRequest(delay = delayMinutes)) }

    suspend fun unlock(delayMinutes: Int = 0): ApiResult<Unit> =
        executeCommand { api.unlock(LockRequest(delay = delayMinutes)) }

    suspend fun alert(request: AlertRequest = AlertRequest()): ApiResult<Unit> =
        executeCommand { api.alert(request) }

    suspend fun cancelAlert(): ApiResult<Unit> = executeCommand { api.cancelAlert() }

    suspend fun flashLights(request: FlashLightsRequest = FlashLightsRequest()): ApiResult<Unit> =
        executeCommand { api.flashLights(request) }

    suspend fun stopLights(): ApiResult<Unit> = executeCommand { api.stopLights() }

    private suspend fun executeCommand(
        call: suspend () -> Response<ActionCommandResponse>,
    ): ApiResult<Unit> = executeRequest(
        call = call,
        transform = { body ->
            if (body?.isSuccess == true) {
                ApiResult.Success(Unit)
            } else {
                ApiResult.Error("Command did not succeed (${body?.status ?: "empty response"})")
            }
        },
    )

    private suspend fun <T, R> executeRequest(
        call: suspend () -> Response<T>,
        transform: (T?) -> ApiResult<R>,
    ): ApiResult<R> {
        return try {
            val response = call()
            if (response.isSuccessful) {
                transform(response.body())
            } else {
                val errorBody = response.errorBody()?.string()
                val parsedMessage = parseErrorMessage(errorBody)
                ApiResult.Error(
                    message = parsedMessage ?: "HTTP ${response.code()} ${response.message()}".trim(),
                    httpCode = response.code(),
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: InvalidBackendUrlException) {
            ApiResult.Error(e.message ?: "Invalid backend URL", cause = e)
        } catch (e: SocketTimeoutException) {
            ApiResult.Error("Request timed out waiting for truck", cause = e)
        } catch (e: UnknownHostException) {
            ApiResult.Error("Cannot resolve backend host", cause = e)
        } catch (e: IOException) {
            ApiResult.Error(e.message ?: "Network error", cause = e)
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Unexpected error", cause = e)
        }
    }

    private fun parseErrorMessage(rawErrorBody: String?): String? {
        if (rawErrorBody.isNullOrBlank()) return null
        return try {
            json.decodeFromString<ApiErrorResponse>(rawErrorBody)
                .error
                ?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val PLACEHOLDER_BASE_URL = "https://placeholder.chevywear.local/"
        private const val JSON_MEDIA_TYPE = "application/json"
        const val DEFAULT_CONNECT_TIMEOUT_SECONDS = 15L
        const val DEFAULT_READ_TIMEOUT_SECONDS = 120L
        const val DEFAULT_CALL_TIMEOUT_SECONDS = 120L
    }
}
