package com.mqbcoding.stats.telemetry

/**
 * Threshold-based safety/telemetry alarm evaluator with hysteresis to prevent UI flicker.
 * Monitors engine oil overheating, battery undervoltage, and oil warmup readiness.
 */
class AlarmMonitor(
    var oilOverheatThresholdC: Float = DEFAULT_OIL_OVERHEAT_C,
    var oilWarmupThresholdC: Float = DEFAULT_OIL_WARMUP_C,
    var batteryLowThresholdV: Float = DEFAULT_BATTERY_LOW_V
) {
    data class AlarmState(
        val oilOverheat: Boolean = false,
        val batteryLow: Boolean = false,
        val oilWarmupReached: Boolean = false,
        val oilTempC: Float? = null,
        val batteryVoltageV: Float? = null
    ) {
        val hasCriticalAlarm: Boolean
            get() = oilOverheat || batteryLow
    }

    private var oilOverheatActive = false
    private var batteryLowActive = false
    private var oilWarmupActive = false

    fun evaluate(measurements: Map<String, Any?>): AlarmState {
        val oil = (measurements["oilTemperature"] as? Number)?.toFloat()
        val battery = (measurements["batteryVoltage"] as? Number)?.toFloat()

        if (oil != null) {
            if (!oilOverheatActive && oil >= oilOverheatThresholdC) {
                oilOverheatActive = true
            } else if (oilOverheatActive && oil < oilOverheatThresholdC - OIL_OVERHEAT_HYSTERESIS_C) {
                oilOverheatActive = false
            }

            if (!oilWarmupActive && oil >= oilWarmupThresholdC) {
                oilWarmupActive = true
            } else if (oilWarmupActive && oil < oilWarmupThresholdC - OIL_WARMUP_HYSTERESIS_C) {
                oilWarmupActive = false
            }
        }

        if (battery != null && battery > 0.5f) {
            if (!batteryLowActive && battery < batteryLowThresholdV) {
                batteryLowActive = true
            } else if (batteryLowActive && battery >= batteryLowThresholdV + BATTERY_HYSTERESIS_V) {
                batteryLowActive = false
            }
        }

        return AlarmState(
            oilOverheat = oilOverheatActive,
            batteryLow = batteryLowActive,
            oilWarmupReached = oilWarmupActive,
            oilTempC = oil,
            batteryVoltageV = battery
        )
    }

    fun reset() {
        oilOverheatActive = false
        batteryLowActive = false
        oilWarmupActive = false
    }

    companion object {
        const val DEFAULT_OIL_OVERHEAT_C = 120f
        const val DEFAULT_OIL_WARMUP_C = 75f
        const val DEFAULT_BATTERY_LOW_V = 11.8f
        private const val OIL_OVERHEAT_HYSTERESIS_C = 5f
        private const val OIL_WARMUP_HYSTERESIS_C = 10f
        private const val BATTERY_HYSTERESIS_V = 0.3f
    }
}
