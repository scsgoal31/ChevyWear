package com.example.chevywear.data.remote

import com.example.chevywear.data.remote.dto.DiagnosticsResponse
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class DiagnosticsParserTest {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    @Test
    fun `parses metric diagnostics payload and converts kPa to PSI and km to miles`() {
        val rawJson = """
            {
              "status": "success",
              "response": {
                "data": {
                  "name": "VEHICLE_HEALTH",
                  "displayName": "Vehicle Health",
                  "status": "GREEN",
                  "statusColor": "GREEN",
                  "recommendedLiveProbe": false,
                  "cts": "2026-12-11T17:26:19.723Z",
                  "diagnostics": [
                    {
                      "name": "FUEL",
                      "displayName": "Fuel",
                      "diagnosticElements": [
                        { "name": "FUEL LEVEL", "value": "74.2", "uom": "%" },
                        { "name": "FUEL RANGE", "value": "450", "uom": "KM" }
                      ]
                    },
                    {
                      "name": "OIL",
                      "displayName": "Oil Life",
                      "diagnosticElements": [
                        { "name": "OIL LIFE", "value": "63", "uom": "%" }
                      ]
                    },
                    {
                      "name": "ODOMETER",
                      "displayName": "Odometer",
                      "diagnosticElements": [
                        { "name": "ODOMETER", "value": "16093.44", "uom": "KM" }
                      ]
                    },
                    {
                      "name": "TIRE_PRESSURE",
                      "displayName": "Tire Pressure",
                      "diagnosticElements": [
                        { "name": "TIRE PRESSURE LF", "value": "248", "uom": "kPa", "status": "NORMAL", "statusColor": "GREEN" },
                        { "name": "TIRE PRESSURE RF", "value": "248", "uom": "kPa", "status": "NORMAL", "statusColor": "GREEN" },
                        { "name": "TIRE PRESSURE LR", "value": "210", "uom": "kPa", "status": "LOW", "statusColor": "YELLOW" },
                        { "name": "TIRE PRESSURE RR", "value": "248", "uom": "kPa", "status": "NORMAL", "statusColor": "GREEN" }
                      ]
                    }
                  ],
                  "advDiagnostics": {
                    "advDiagnosticsStatus": "GREEN",
                    "unknownFutureField": 42
                  }
                }
              }
            }
        """.trimIndent()

        val response = json.decodeFromString<DiagnosticsResponse>(rawJson)
        val parsed = DiagnosticsParser.parse(response.response?.data)

        assertEquals(74, parsed.fuelLevelPercent)
        assertEquals(280, parsed.fuelRangeMiles)
        assertEquals(63, parsed.oilLifePercent)
        assertNotNull(parsed.odometerMiles)
        assertEquals(10000.0, parsed.odometerMiles!!, 0.5)
        assertEquals("GREEN", parsed.overallStatus)
        assertEquals("2026-12-11T17:26:19.723Z", parsed.updatedAtIso)

        assertNotNull(parsed.tirePressures.frontLeft?.pressurePsi)
        assertEquals(36.0, parsed.tirePressures.frontLeft!!.pressurePsi!!, 0.2)
        assertEquals(36.0, parsed.tirePressures.frontRight!!.pressurePsi!!, 0.2)
        assertEquals(30.5, parsed.tirePressures.rearLeft!!.pressurePsi!!, 0.2)
        assertEquals("YELLOW", parsed.tirePressures.rearLeft!!.statusColor)
        assertEquals(36.0, parsed.tirePressures.rearRight!!.pressurePsi!!, 0.2)
    }

    @Test
    fun `preserves imperial units and tolerates missing or null values`() {
        val rawJson = """
            {
              "status": "success",
              "response": {
                "data": {
                  "cts": "2026-12-11T18:00:00Z",
                  "diagnostics": [
                    {
                      "name": "ODOMETER",
                      "value": "4521.5",
                      "uom": "MI"
                    },
                    {
                      "name": "TIRE_PRESSURE",
                      "diagnosticElements": [
                        { "name": "TIRE PRESSURE LF", "value": "38", "uom": "PSI" },
                        { "name": "TIRE PRESSURE RF", "value": null, "uom": "PSI" }
                      ]
                    }
                  ]
                }
              }
            }
        """.trimIndent()

        val response = json.decodeFromString<DiagnosticsResponse>(rawJson)
        val parsed = DiagnosticsParser.parse(response.response?.data)

        assertNull(parsed.fuelLevelPercent)
        assertNull(parsed.oilLifePercent)
        assertEquals(4521.5, parsed.odometerMiles!!, 0.01)
        assertEquals(38.0, parsed.tirePressures.frontLeft!!.pressurePsi!!, 0.01)
        assertNull(parsed.tirePressures.frontRight?.pressurePsi)
    }
}
