package com.mqbcoding.stats.telemetry

import android.content.SharedPreferences
import org.junit.Assert.*
import org.junit.Test

class ConfigBackupManagerTest {

    private class InMemorySharedPreferences : SharedPreferences {
        val data = linkedMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = LinkedHashMap(data)
        override fun getString(key: String?, defValue: String?) = data[key] as? String ?: defValue
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?) = data[key] as? MutableSet<String> ?: defValues
        override fun getInt(key: String?, defValue: Int) = (data[key] as? Int) ?: defValue
        override fun getLong(key: String?, defValue: Long) = (data[key] as? Long) ?: defValue
        override fun getFloat(key: String?, defValue: Float) = (data[key] as? Float) ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean) = (data[key] as? Boolean) ?: defValue
        override fun contains(key: String?) = data.containsKey(key)
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val pending = linkedMapOf<String, Any?>()
            private var clearAll = false

            override fun putString(key: String?, value: String?) = apply { if (key != null) pending[key] = value }
            override fun putStringSet(key: String?, values: MutableSet<String>?) = apply { if (key != null) pending[key] = values }
            override fun putInt(key: String?, value: Int) = apply { if (key != null) pending[key] = value }
            override fun putLong(key: String?, value: Long) = apply { if (key != null) pending[key] = value }
            override fun putFloat(key: String?, value: Float) = apply { if (key != null) pending[key] = value }
            override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) pending[key] = value }
            override fun remove(key: String?) = apply { if (key != null) pending[key] = null }
            override fun clear() = apply { clearAll = true }
            override fun commit(): Boolean { apply(); return true }
            override fun apply() {
                if (clearAll) data.clear()
                for ((k, v) in pending) {
                    if (v == null) data.remove(k) else data[k] = v
                }
            }
        }
    }

    @Test
    fun roundTripExportAndImportRestoresPreferences() {
        val src = InMemorySharedPreferences()
        src.data["selectedTheme"] = "VW R Digital"
        src.data["demoModeActive"] = true
        src.data["oilOverheatThreshold"] = "120"
        src.data["pref_notif_prompt_shown"] = true

        val json = ConfigBackupManager.exportToJson(src)
        assertFalse(json.contains("pref_notif_prompt_shown"))

        val dst = InMemorySharedPreferences()
        val imported = ConfigBackupManager.importFromJson(json, dst)
        assertEquals(3, imported)
        assertEquals("VW R Digital", dst.getString("selectedTheme", null))
        assertTrue(dst.getBoolean("demoModeActive", false))
        assertEquals("120", dst.getString("oilOverheatThreshold", null))
    }
}
