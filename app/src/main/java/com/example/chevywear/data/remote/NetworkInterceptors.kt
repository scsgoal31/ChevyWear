package com.example.chevywear.data.remote

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

class InvalidBackendUrlException(message: String) : IOException(message)

/**
 * Rewrites Retrofit's placeholder base URL to the currently configured backend URL on each request,
 * allowing runtime URL updates from the Settings screen without recreating OkHttp connection pools.
 */
class DynamicBaseUrlInterceptor(
    private val configProvider: BackendConfigProvider,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val settings = configProvider.currentSettings()
        val targetBaseUrl = settings.parsedHttpUrl
            ?: throw InvalidBackendUrlException("Backend URL is not configured or invalid.")

        val originalUrl = request.url
        val rewrittenUrl = targetBaseUrl.newBuilder().apply {
            for (segment in originalUrl.encodedPathSegments) {
                if (segment.isNotEmpty()) {
                    addEncodedPathSegment(segment)
                }
            }
            encodedQuery(originalUrl.encodedQuery)
            encodedFragment(originalUrl.encodedFragment)
        }.build()

        return chain.proceed(
            request.newBuilder()
                .url(rewrittenUrl)
                .build()
        )
    }
}

/**
 * Attaches `Authorization: Bearer <token>` on all API endpoints while omitting auth on `/health`.
 */
class AuthInterceptor(
    private val configProvider: BackendConfigProvider,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val path = request.url.encodedPath.trimEnd('/')
        val isHealthEndpoint = path == "/health" || path.endsWith("/health")

        val builder = request.newBuilder()
            .header("Accept", "application/json")

        if (!isHealthEndpoint) {
            val token = configProvider.currentSettings().apiKey.trim()
            if (token.isNotEmpty()) {
                builder.header("Authorization", "Bearer $token")
            }
        }

        return chain.proceed(builder.build())
    }
}
