package com.mqbcoding.stats.telemetry

/**
 * Unified telemetry provider contract feeding measurements keyed by ExLAP/MQB-PM names
 * (e.g. oilTemperature, coolantTemperature, relChargingAirPressure, gearboxOilTemperature).
 */
interface TelemetryProvider {
    val source: TelemetrySource
    fun start()
    fun stop()
    fun isActive(): Boolean
    fun getLatestMeasurements(): Map<String, Any>
}
