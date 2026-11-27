package com.mqbcoding.stats.telemetry

import org.junit.Assert.*
import org.junit.Test

class AlarmMonitorTest {

    @Test
    fun oilOverheatHysteresisPreventsFlicker() {
        val monitor = AlarmMonitor(oilOverheatThresholdC = 120f)

        val normal = monitor.evaluate(mapOf("oilTemperature" to 105f, "batteryVoltage" to 14.1f))
        assertFalse(normal.oilOverheat)
        assertFalse(normal.hasCriticalAlarm)

        val hot = monitor.evaluate(mapOf("oilTemperature" to 121f, "batteryVoltage" to 14.1f))
        assertTrue(hot.oilOverheat)
        assertTrue(hot.hasCriticalAlarm)

        // Still active at 118C due to 5C hysteresis
        val cooling = monitor.evaluate(mapOf("oilTemperature" to 118f, "batteryVoltage" to 14.1f))
        assertTrue(cooling.oilOverheat)

        // Clears below 115C
        val safe = monitor.evaluate(mapOf("oilTemperature" to 114f, "batteryVoltage" to 14.1f))
        assertFalse(safe.oilOverheat)
        assertFalse(safe.hasCriticalAlarm)
    }

    @Test
    fun batteryUndervoltageTriggersAndRecoversWithHysteresis() {
        val monitor = AlarmMonitor(batteryLowThresholdV = 11.8f)

        assertFalse(monitor.evaluate(mapOf("batteryVoltage" to 12.2f)).batteryLow)
        assertTrue(monitor.evaluate(mapOf("batteryVoltage" to 11.5f)).batteryLow)
        assertTrue(monitor.evaluate(mapOf("batteryVoltage" to 11.95f)).batteryLow)
        assertFalse(monitor.evaluate(mapOf("batteryVoltage" to 12.2f)).batteryLow)
    }
}
