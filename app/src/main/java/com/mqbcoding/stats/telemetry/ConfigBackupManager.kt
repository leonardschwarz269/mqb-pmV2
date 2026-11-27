package com.mqbcoding.stats.telemetry

import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken

/**
 * Exports and restores user preferences (themes, gauges, alarms, presets) as JSON.
 */
object ConfigBackupManager {

    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()
    private val mapType = object : TypeToken<Map<String, Any?>>() {}.type

    private val excludedKeys = setOf("pref_notif_prompt_shown")

    @JvmStatic
    fun exportToJson(prefs: SharedPreferences): String {
        val filtered = linkedMapOf<String, Any?>()
        for ((k, v) in prefs.all) {
            if (k !in excludedKeys && isSupportedValue(v)) {
                filtered[k] = v
            }
        }
        return gson.toJson(filtered)
    }

    @JvmStatic
    fun importFromJson(json: String, prefs: SharedPreferences): Int {
        val parsed: Map<String, Any?> = gson.fromJson(json, mapType)
            ?: throw IllegalArgumentException("Empty backup JSON")
        val editor = prefs.edit()
        var count = 0
        for ((k, v) in parsed) {
            if (k in excludedKeys || v == null) continue
            when (v) {
                is Boolean -> { editor.putBoolean(k, v); count++ }
                is String -> { editor.putString(k, v); count++ }
                is Number -> {
                    val d = v.toDouble()
                    if (d % 1.0 == 0.0 && d in Int.MIN_VALUE.toDouble()..Int.MAX_VALUE.toDouble()) {
                        editor.putInt(k, v.toInt())
                    } else {
                        editor.putFloat(k, v.toFloat())
                    }
                    count++
                }
            }
        }
        editor.apply()
        return count
    }

    private fun isSupportedValue(v: Any?): Boolean {
        return v is Boolean || v is String || v is Int || v is Long || v is Float
    }
}
