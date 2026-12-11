package com.example.chevywear.data.remote

import com.example.chevywear.domain.model.BackendSettings

/**
 * Provides the currently active backend URL and bearer token synchronously for OkHttp
 * interceptors, while allowing runtime updates from the Settings screen.
 */
fun interface BackendConfigProvider {
    fun currentSettings(): BackendSettings
}
