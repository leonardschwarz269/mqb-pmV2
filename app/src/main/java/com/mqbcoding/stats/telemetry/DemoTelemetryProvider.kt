package com.mqbcoding.stats.telemetry

import kotlin.math.cos
import kotlin.math.sin

/**
 * Built-in telemetry simulator for phone/emulator preview and client demonstrations
 * without connecting to a vehicle or OBD2 dongle.
 */
class DemoTelemetryProvider : TelemetryProvider {

    enum class DrivingPreset(val prefValue: String) {
        WARMUP("warmup"),
        CITY("city"),
        SPORT("sport");

        companion object {
            @JvmStatic
            fun fromPref(value: String?): DrivingPreset {
                return values().firstOrNull { it.prefValue == value } ?: SPORT
            }
        }
    }

    override val source: TelemetrySource = TelemetrySource.DEMO

    @Volatile
    private var running: Boolean = false

    @Volatile
    var preset: DrivingPreset = DrivingPreset.SPORT

    @Volatile
    var overheatSimulation: Boolean = false

    private var phaseSeconds: Double = 0.0

    override fun start() {
        running = true
    }

    override fun stop() {
        running = false
    }

    override fun isActive(): Boolean = running

    fun advance(deltaSeconds: Double): Map<String, Any> {
        if (deltaSeconds > 0.0) {
            phaseSeconds += deltaSeconds
        }
        return sampleAt(phaseSeconds, preset, overheatSimulation)
    }

    override fun getLatestMeasurements(): Map<String, Any> {
        return sampleAt(phaseSeconds, preset, overheatSimulation)
    }

    companion object {
        @JvmStatic
        fun sampleAt(
            t: Double,
            preset: DrivingPreset,
            overheat: Boolean
        ): Map<String, Any> {
            val baseOil: Float
            val baseCoolant: Float
            val baseDsg: Float
            val baseBoost: Float
            val baseRpm: Float
            val baseSpeed: Float
            val baseTorque: Float
            val gear: String
            val baseIat: Float

            when (preset) {
                DrivingPreset.WARMUP -> {
                    baseOil = 64f
                    baseCoolant = 72f
                    baseDsg = 52f
                    baseBoost = 0.15f
                    baseRpm = 1450f
                    baseSpeed = 34f
                    baseTorque = 145f
                    gear = "D2"
                    baseIat = 26f
                }
                DrivingPreset.CITY -> {
                    baseOil = 94f
                    baseCoolant = 90f
                    baseDsg = 79f
                    baseBoost = 0.55f
                    baseRpm = 2100f
                    baseSpeed = 62f
                    baseTorque = 230f
                    gear = "D5"
                    baseIat = 33f
                }
                DrivingPreset.SPORT -> {
                    baseOil = 101f
                    baseCoolant = 91f
                    baseDsg = 86f
                    baseBoost = 1.42f
                    baseRpm = 4850f
                    baseSpeed = 118f
                    baseTorque = 385f
                    gear = "S3"
                    baseIat = 38f
                }
            }

            val oil = if (overheat) 124f + sin(t * 0.4).toFloat() * 1.2f
            else (baseOil + sin(t * 0.35).toFloat() * 2.5f)
            val dsg = baseDsg + cos(t * 0.3).toFloat() * 1.8f
            val boost = (baseBoost + sin(t * 1.4).toFloat() * 0.42f + cos(t * 0.7).toFloat() * 0.12f)
                .coerceIn(-0.25f, 1.85f)
            val rpm = (baseRpm + sin(t * 1.4).toFloat() * 950f).coerceIn(850f, 6500f)
            val speed = (baseSpeed + sin(t * 0.8).toFloat() * 16f).coerceIn(0f, 210f)
            val torque = (baseTorque + sin(t * 1.4).toFloat() * 85f).coerceIn(40f, 440f)
            val battery = 14.1f + cos(t * 0.2).toFloat() * 0.1f

            return mapOf(
                "oilTemperature" to oil,
                "coolantTemperature" to baseCoolant,
                "gearboxOilTemperature" to dsg,
                "relChargingAirPressure" to boost,
                "absChargingAirPressure" to (boost + 1.0f),
                "batteryVoltage" to battery,
                "engineSpeed" to rpm,
                "vehicleSpeed" to speed,
                "vehicleSpeed.unit" to "km/h",
                "currentTorque" to torque,
                "currentGear" to gear,
                "intakeAirTemperature" to baseIat,
                "outsideTemperature" to 19.5f
            )
        }
    }
}
