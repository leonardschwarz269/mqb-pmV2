package com.mqbcoding.stats.telemetry

/**
 * Supported telemetry data sources.
 * Phase 1: EXLAP (VAG MIB2/2.5), TORQUE (OBD2 / MIB3), DEMO (simulator), AUTO.
 * Phase 2 ready: ELM327_DIRECT (direct Bluetooth SPP/BLE without Torque Pro).
 */
enum class TelemetrySource(val prefValue: String) {
    AUTO("auto"),
    EXLAP("exlap"),
    TORQUE("torque"),
    DEMO("demo"),
    ELM327_DIRECT("elm327_phase2");

    companion object {
        @JvmStatic
        fun fromPref(value: String?): TelemetrySource {
            return values().firstOrNull { it.prefValue == value } ?: AUTO
        }
    }
}
