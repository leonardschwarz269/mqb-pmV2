package com.mqbcoding.stats.telemetry

/**
 * Reference mapping of Torque Pro / OBD2 & VAG MQB/MQB Evo UDS Mode 22 PIDs
 * for MIB3 vehicles where the legacy VAG ExLAP channel is absent.
 *
 * SFD note: Read-only OBD2 Mode 01 and UDS Service 0x22 queries to ECU (0x7E0)
 * and TCU/DSG (0x7E1) do NOT require SFD unlocking.
 */
object TorqueMib3Profile {

    data class PidDefinition(
        val exlapKey: String,
        val torquePrefValue: String,
        val obdHeader: String,
        val modeAndPid: String,
        val unit: String,
        val notes: String
    )

    val mib3Pids: List<PidDefinition> = listOf(
        PidDefinition(
            exlapKey = "oilTemperature",
            torquePrefValue = "torque-oiltemperature_0x5c",
            obdHeader = "7E0",
            modeAndPid = "015C / 221010",
            unit = "°C",
            notes = "Стандартный PID 015C; на части MQB Evo требуется UDS Mode 22"
        ),
        PidDefinition(
            exlapKey = "coolantTemperature",
            torquePrefValue = "torque-enginecoolanttemp_0x05",
            obdHeader = "7E0",
            modeAndPid = "0105",
            unit = "°C",
            notes = "Стандартный OBD2 PID, работает на всех MIB3 без доп. настроек"
        ),
        PidDefinition(
            exlapKey = "relChargingAirPressure",
            torquePrefValue = "torque-turboboost_0xff1202",
            obdHeader = "7E0",
            modeAndPid = "010B / FF1202",
            unit = "бар",
            notes = "Давление наддува (MAP минус атмосфера)"
        ),
        PidDefinition(
            exlapKey = "gearboxOilTemperature",
            torquePrefValue = "torque-transmissiontemp_0xfe1805",
            obdHeader = "7E1",
            modeAndPid = "221014 / FE1805",
            unit = "°C",
            notes = "Температура масла DSG DQ381/DQ200 (блок 7E1)"
        ),
        PidDefinition(
            exlapKey = "batteryVoltage",
            torquePrefValue = "torque-voltage_0xff1238",
            obdHeader = "7E0",
            modeAndPid = "0142 / FF1238",
            unit = "В",
            notes = "Напряжение бортовой сети с ЭБУ/адаптера"
        ),
        PidDefinition(
            exlapKey = "engineSpeed",
            torquePrefValue = "torque-rpm_0x0c",
            obdHeader = "7E0",
            modeAndPid = "010C",
            unit = "об/мин",
            notes = "Обороты двигателя"
        ),
        PidDefinition(
            exlapKey = "vehicleSpeed",
            torquePrefValue = "torque-speed_0x0d",
            obdHeader = "7E0",
            modeAndPid = "010D",
            unit = "км/ч",
            notes = "Скорость автомобиля"
        )
    )

    @JvmStatic
    fun resolveExlapKey(torqueQuery: String?): String? {
        if (torqueQuery.isNullOrBlank()) return null
        return mib3Pids.firstOrNull { it.torquePrefValue == torqueQuery }?.exlapKey
    }

    @JvmStatic
    fun getAllTorqueKeys(): List<String> = mib3Pids.map { it.torquePrefValue }
}
