package com.mqbcoding.stats

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Ключ порога оборотов должен совпадать с ключом в res/xml/settings.xml. */
class EngineSpeedMonitorKeyTest {

    @Test
    fun warnKeyMatchesSettingsXml() {
        val source = readSource("src/main/java/com/mqbcoding/stats/EngineSpeedMonitor.kt")
        val settings = readSource("src/main/res/xml/settings.xml")

        assertTrue("EngineSpeedMonitor must read engineSpeedESWarn",
                source.contains("PREF_ES_WARN = \"engineSpeedESWarn\""))
        assertTrue("settings.xml must define engineSpeedESWarn",
                settings.contains("android:key=\"engineSpeedESWarn\""))
        assertFalse("engineSpeedESWarm is a typo and is never written by the UI",
                source.contains("\"engineSpeedESWarm\""))
    }

    private fun readSource(path: String): String {
        val file = File(path)
        if (file.exists()) return file.readText(Charsets.UTF_8)
        val nested = File("app").resolve(path)
        if (nested.exists()) return nested.readText(Charsets.UTF_8)
        throw AssertionError("Source not found: $path")
    }
}
