package com.example.chevywear.data.remote

import com.example.chevywear.domain.model.ApiResult
import com.example.chevywear.domain.model.BackendSettings
import com.example.chevywear.domain.model.normalizeBackendBaseUrl
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class OnStarApiClientTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun `normalizeBackendBaseUrl repairs scheme, trailing slashes, and accidental api suffix`() {
        assertEquals(
            "https://onstar.example.com",
            normalizeBackendBaseUrl("https:/onstar.example.com/api/"),
        )
        assertEquals(
            "https://onstar.example.com",
            normalizeBackendBaseUrl("onstar.example.com"),
        )
        assertEquals(
            "http://localhost:8080",
            normalizeBackendBaseUrl("http://localhost:8080/api"),
        )
    }

    @Test
    fun `health endpoint omits Authorization header`() = runTest {
        server.enqueue(MockResponse(code = 200, body = """{"status":"ok"}"""))

        val client = OnStarApiClient(
            configProvider = {
                BackendSettings(
                    baseUrl = server.url("/").toString(),
                    apiKey = "secret-token-123",
                )
            },
            connectTimeoutSeconds = 5,
            readTimeoutSeconds = 5,
            callTimeoutSeconds = 5,
        )

        val result = client.checkHealth()
        assertEquals(ApiResult.Success(true), result)

        val recorded = server.takeRequest()
        assertEquals("/health", recorded.url.encodedPath)
        assertNull(recorded.headers["Authorization"])
    }

    @Test
    fun `action commands send Bearer token and accept both v2 and legacy v1 payloads`() = runTest {
        server.enqueue(
            MockResponse(
                code = 200,
                body = """
                    {
                      "status": "success",
                      "response": {
                        "status": 200,
                        "statusText": "OK",
                        "data": { "requestId": "req-1", "status": "SUCCESS" }
                      }
                    }
                """.trimIndent(),
            )
        )
        server.enqueue(
            MockResponse(
                code = 200,
                body = """
                    {
                      "status": "success",
                      "response": {
                        "status": 200,
                        "data": { "commandResponse": { "status": "success", "type": "lockDoor" } }
                      }
                    }
                """.trimIndent(),
            )
        )

        var currentSettings = BackendSettings(
            baseUrl = server.url("/").toString(),
            apiKey = "my-bearer-token",
        )
        val client = OnStarApiClient(
            configProvider = { currentSettings },
            connectTimeoutSeconds = 5,
            readTimeoutSeconds = 5,
            callTimeoutSeconds = 5,
        )

        assertEquals(ApiResult.Success(Unit), client.remoteStart())
        val startReq = server.takeRequest()
        assertEquals("POST", startReq.method)
        assertEquals("/api/start", startReq.url.encodedPath)
        assertEquals("Bearer my-bearer-token", startReq.headers["Authorization"])
        assertTrue(startReq.headers["Content-Type"].orEmpty().startsWith("application/json"))

        // Update token dynamically and verify the next request picks it up immediately
        currentSettings = currentSettings.copy(apiKey = "rotated-token")
        assertEquals(ApiResult.Success(Unit), client.lock(delayMinutes = 0))
        val lockReq = server.takeRequest()
        assertEquals("POST", lockReq.method)
        assertEquals("/api/lock", lockReq.url.encodedPath)
        assertEquals("Bearer rotated-token", lockReq.headers["Authorization"])
    }

    @Test
    fun `parses server error body on 401 and 500 responses`() = runTest {
        server.enqueue(MockResponse(code = 401, body = """{"error":"Unauthorized"}"""))
        server.enqueue(MockResponse(code = 500, body = """{"error":"Command Timeout","details":{}}"""))

        val client = OnStarApiClient(
            configProvider = {
                BackendSettings(baseUrl = server.url("/").toString(), apiKey = "bad-token")
            },
            connectTimeoutSeconds = 5,
            readTimeoutSeconds = 5,
            callTimeoutSeconds = 5,
        )

        val unauth = client.remoteStart() as ApiResult.Error
        assertEquals(401, unauth.httpCode)
        assertEquals("Unauthorized", unauth.message)

        val timeout = client.lock() as ApiResult.Error
        assertEquals(500, timeout.httpCode)
        assertEquals("Command Timeout", timeout.message)
    }

    @Test
    fun `verifyConnection checks health and vehicles metadata`() = runTest {
        server.enqueue(MockResponse(code = 200, body = """{"status":"ok"}"""))
        server.enqueue(
            MockResponse(
                code = 200,
                body = """
                    {
                      "data": {
                        "vehicles": [
                          {
                            "vin": "3GCUKJEL0SG165422",
                            "year": "2025",
                            "make": "Chevrolet",
                            "model": "Silverado"
                          }
                        ]
                      }
                    }
                """.trimIndent(),
            )
        )

        val client = OnStarApiClient(
            configProvider = {
                BackendSettings(baseUrl = server.url("/").toString(), apiKey = "valid-key")
            },
            connectTimeoutSeconds = 5,
            readTimeoutSeconds = 5,
            callTimeoutSeconds = 5,
        )

        val ok = client.verifyConnection()
        assertTrue(ok.serverReachable)
        assertTrue(ok.authVerified)
        assertEquals("2025 Chevrolet Silverado", ok.vehicleLabel)
    }

    @Test
    fun `verifyConnection reports missing token when health succeeds`() = runTest {
        server.enqueue(MockResponse(code = 200, body = """{"status":"ok"}"""))

        val client = OnStarApiClient(
            configProvider = {
                BackendSettings(baseUrl = server.url("/").toString(), apiKey = "")
            },
            connectTimeoutSeconds = 5,
            readTimeoutSeconds = 5,
            callTimeoutSeconds = 5,
        )

        val result = client.verifyConnection()
        assertTrue(result.serverReachable)
        assertFalse(result.authVerified)
        assertTrue(result.message.contains("Token missing"))
    }
}
