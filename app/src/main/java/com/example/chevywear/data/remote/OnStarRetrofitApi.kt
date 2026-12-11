package com.example.chevywear.data.remote

import com.example.chevywear.data.remote.dto.ActionCommandResponse
import com.example.chevywear.data.remote.dto.AlertRequest
import com.example.chevywear.data.remote.dto.DiagnosticsResponse
import com.example.chevywear.data.remote.dto.EmptyRequest
import com.example.chevywear.data.remote.dto.FlashLightsRequest
import com.example.chevywear.data.remote.dto.HealthResponse
import com.example.chevywear.data.remote.dto.LocationResponse
import com.example.chevywear.data.remote.dto.LockRequest
import com.example.chevywear.data.remote.dto.VehiclesResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface OnStarRetrofitApi {

    @GET("health")
    suspend fun health(): Response<HealthResponse>

    @GET("api/vehicles")
    suspend fun vehicles(): Response<VehiclesResponse>

    @GET("api/diagnostics")
    suspend fun diagnostics(): Response<DiagnosticsResponse>

    @GET("api/location")
    suspend fun location(): Response<LocationResponse>

    @POST("api/start")
    suspend fun start(@Body body: EmptyRequest = EmptyRequest()): Response<ActionCommandResponse>

    @POST("api/cancel-start")
    suspend fun cancelStart(@Body body: EmptyRequest = EmptyRequest()): Response<ActionCommandResponse>

    @POST("api/lock")
    suspend fun lock(@Body body: LockRequest = LockRequest()): Response<ActionCommandResponse>

    @POST("api/unlock")
    suspend fun unlock(@Body body: LockRequest = LockRequest()): Response<ActionCommandResponse>

    @POST("api/alert")
    suspend fun alert(@Body body: AlertRequest = AlertRequest()): Response<ActionCommandResponse>

    @POST("api/cancel-alert")
    suspend fun cancelAlert(@Body body: EmptyRequest = EmptyRequest()): Response<ActionCommandResponse>

    @POST("api/flash-lights")
    suspend fun flashLights(
        @Body body: FlashLightsRequest = FlashLightsRequest(),
    ): Response<ActionCommandResponse>

    @POST("api/stop-lights")
    suspend fun stopLights(@Body body: EmptyRequest = EmptyRequest()): Response<ActionCommandResponse>
}
