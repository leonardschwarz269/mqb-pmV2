package com.mqbcoding.stats.ui

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.preference.PreferenceManager
import android.view.View
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.mqbcoding.stats.R
import com.mqbcoding.stats.telemetry.DemoTelemetryProvider

class CoolwalkPreviewActivity : AppCompatActivity() {

    private lateinit var previewDash: DashboardPreviewView
    private lateinit var sideCards: View
    private lateinit var btnSplit: Button
    private lateinit var prefs: SharedPreferences

    private val demoProvider = DemoTelemetryProvider()
    private val handler = Handler(Looper.getMainLooper())
    private var splitMode = true
    private var alarmTest = false
    private var currentTheme = "VW R Digital"

    private val tickRunnable = object : Runnable {
        override fun run() {
            demoProvider.overheatSimulation = alarmTest
            val sample = demoProvider.advance(0.25)
            previewDash.updateFromMeasurements(sample)
            handler.postDelayed(this, 250L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.setBackgroundColor(android.graphics.Color.parseColor("#090C12"))
        setContentView(R.layout.activity_coolwalk_preview)

        val rootView = findViewById<View>(R.id.coolwalkRoot)
        val baseLeft = rootView.paddingLeft
        val baseTop = rootView.paddingTop
        val baseRight = rootView.paddingRight
        val baseBottom = rootView.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.setPadding(
                baseLeft + bars.left,
                baseTop + bars.top,
                baseRight + bars.right,
                baseBottom + bars.bottom
            )
            insets
        }

        prefs = PreferenceManager.getDefaultSharedPreferences(this)
        previewDash = findViewById(R.id.coolwalkPreviewDash)
        sideCards = findViewById(R.id.coolwalkSideCards)
        btnSplit = findViewById(R.id.btnToggleSplit)

        currentTheme = prefs.getString("selectedTheme", "VW R Digital") ?: "VW R Digital"
        if (currentTheme == "Daylight") {
            currentTheme = "VW R Digital"
        }
        previewDash.setThemeName(currentTheme)
        previewDash.setSourceLabel(getString(R.string.source_badge_demo))
        val oilThresh = prefs.getString("oilOverheatThreshold", "120")?.toFloatOrNull() ?: 120f
        val batThresh = prefs.getString("batteryLowThreshold", "11.8")?.toFloatOrNull() ?: 11.8f
        previewDash.setThresholds(oilThresh, batThresh, true)

        findViewById<Button>(R.id.btnBackSettings).setOnClickListener { finish() }

        findViewById<Button>(R.id.btnOpenLiveCarUi).setOnClickListener {
            startActivity(
                Intent(this, CarLiveHostActivity::class.java)
                    .putExtra(CarLiveHostActivity.EXTRA_THEME, currentTheme)
                    .putExtra(CarLiveHostActivity.EXTRA_MODE, if (splitMode) "split" else "full")
                    .putExtra(CarLiveHostActivity.EXTRA_DEMO, true)
                    .putExtra(CarLiveHostActivity.EXTRA_OVERHEAT, alarmTest)
            )
        }

        btnSplit.setOnClickListener {
            splitMode = !splitMode
            sideCards.visibility = if (splitMode) View.VISIBLE else View.GONE
            btnSplit.setText(if (splitMode) R.string.coolwalk_mode_split else R.string.coolwalk_mode_full)
        }

        findViewById<Button>(R.id.btnThemeVwR).setOnClickListener { currentTheme = "VW R Digital"; previewDash.setThemeName(currentTheme) }
        findViewById<Button>(R.id.btnThemeGti).setOnClickListener { currentTheme = "VW GTI"; previewDash.setThemeName(currentTheme) }
        findViewById<Button>(R.id.btnThemeAudi).setOnClickListener { currentTheme = "Audi Virtual Cockpit"; previewDash.setThemeName(currentTheme) }
        findViewById<Button>(R.id.btnThemeSkoda).setOnClickListener { currentTheme = "Skoda vRS"; previewDash.setThemeName(currentTheme) }
        findViewById<Button>(R.id.btnThemeDay).setOnClickListener { currentTheme = "Daylight"; previewDash.setThemeName(currentTheme) }

        findViewById<Button>(R.id.btnPresetSport).setOnClickListener {
            demoProvider.preset = DemoTelemetryProvider.DrivingPreset.SPORT
            previewDash.resetPeaks()
        }
        findViewById<Button>(R.id.btnPresetCity).setOnClickListener {
            demoProvider.preset = DemoTelemetryProvider.DrivingPreset.CITY
            previewDash.resetPeaks()
        }

        val btnAlarm = findViewById<Button>(R.id.btnCoolwalkAlarm)
        btnAlarm.setOnClickListener {
            alarmTest = !alarmTest
            demoProvider.overheatSimulation = alarmTest
            previewDash.updateFromMeasurements(demoProvider.advance(0.0))
        }
    }

    override fun onResume() {
        super.onResume()
        demoProvider.start()
        handler.post(tickRunnable)
    }

    override fun onPause() {
        handler.removeCallbacks(tickRunnable)
        demoProvider.stop()
        super.onPause()
    }
}
