package com.mqbcoding.stats.telemetry

import org.junit.Assert.*
import org.junit.Test

class DemoTelemetryProviderTest {

    @Test
    fun sampleAtProducesExpectedKeysAndRanges() {
        val sample = DemoTelemetryProvider.sampleAt(1.5, DemoTelemetryProvider.DrivingPreset.SPORT, overheat = false)
        assertTrue(sample.containsKey("oilTemperature"))
        assertTrue(sample.containsKey("coolantTemperature"))
        assertTrue(sample.containsKey("gearboxOilTemperature"))
        assertTrue(sample.containsKey("relChargingAirPressure"))
        assertTrue(sample.containsKey("batteryVoltage"))
        assertEquals("S3", sample["currentGear"])

        val oil = (sample["oilTemperature"] as Number).toFloat()
        assertTrue("Oil should be < 115 in normal sport mode, was $oil", oil in 85f..112f)
    }

    @Test
    fun overheatSimulationRaisesOilAboveThreshold() {
        val sample = DemoTelemetryProvider.sampleAt(0.0, DemoTelemetryProvider.DrivingPreset.CITY, overheat = true)
        val oil = (sample["oilTemperature"] as Number).toFloat()
        assertTrue("Overheat oil should be >= 120C, was $oil", oil >= 120f)
    }

    @Test
    fun startStopAndAdvanceChangeLifecycleState() {
        val provider = DemoTelemetryProvider()
        assertFalse(provider.isActive())
        provider.start()
        assertTrue(provider.isActive())
        val first = provider.advance(0.0)
        val second = provider.advance(1.0)
        assertNotEquals(first["relChargingAirPressure"], second["relChargingAirPressure"])
        provider.stop()
        assertFalse(provider.isActive())
    }
}
