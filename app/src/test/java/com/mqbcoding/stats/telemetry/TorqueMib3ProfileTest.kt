package com.mqbcoding.stats.telemetry

import org.junit.Assert.*
import org.junit.Test

class TorqueMib3ProfileTest {

    @Test
    fun resolvesCoreMib3TorqueKeysToExlapKeys() {
        assertEquals("oilTemperature", TorqueMib3Profile.resolveExlapKey("torque-oiltemperature_0x5c"))
        assertEquals("gearboxOilTemperature", TorqueMib3Profile.resolveExlapKey("torque-transmissiontemp_0xfe1805"))
        assertEquals("relChargingAirPressure", TorqueMib3Profile.resolveExlapKey("torque-turboboost_0xff1202"))
        assertNull(TorqueMib3Profile.resolveExlapKey("unknown-pid"))
    }

    @Test
    fun containsExpectedEcuAndTcuHeaders() {
        val headers = TorqueMib3Profile.mib3Pids.map { it.obdHeader }.toSet()
        assertTrue(headers.contains("7E0"))
        assertTrue(headers.contains("7E1"))
        assertTrue(TorqueMib3Profile.getAllTorqueKeys().size >= 7)
    }
}
