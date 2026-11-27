package com.mqbcoding.stats.ui

import android.content.SharedPreferences
import android.graphics.Color
import android.os.Bundle
import android.preference.PreferenceManager
import android.util.TypedValue
import android.view.View
import android.view.Window
import android.widget.Button
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.mqbcoding.stats.DashboardFragment
import com.mqbcoding.stats.R
import com.mqbcoding.stats.ReadingsViewFragment
import com.mqbcoding.stats.StopwatchFragment

/**
 * Landscape Coolwalk simulator hosting the actual automotive UI fragments
 * (DashboardFragment, StopwatchFragment, ReadingsViewFragment) using genuine OEM styles.
 */
class CarLiveHostActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_THEME = "extra_theme"
        const val EXTRA_MODE = "extra_mode"
        const val EXTRA_FRAGMENT = "extra_fragment"
        const val EXTRA_DEMO = "extra_demo"
        const val EXTRA_OVERHEAT = "extra_overheat"
        const val EXTRA_PRESET = "extra_preset"
    }

    private lateinit var prefs: SharedPreferences
    private lateinit var fragmentContainer: FrameLayout
    private lateinit var sideCards: View
    private lateinit var btnSplit: Button

    private var splitMode = false
    private var currentTab = "dashboard"
    private var currentTheme = "VW R Digital"

    override fun onCreate(savedInstanceState: Bundle?) {
        prefs = PreferenceManager.getDefaultSharedPreferences(this)

        val editor = prefs.edit()
        var prefChanged = false
        intent.getStringExtra(EXTRA_THEME)?.let {
            editor.putString("selectedTheme", it)
            prefChanged = true
        }
        if (intent.hasExtra(EXTRA_DEMO)) {
            editor.putBoolean("demoModeActive", intent.getBooleanExtra(EXTRA_DEMO, true))
            prefChanged = true
        }
        if (intent.hasExtra(EXTRA_OVERHEAT)) {
            editor.putBoolean("demoOverheatActive", intent.getBooleanExtra(EXTRA_OVERHEAT, false))
            prefChanged = true
        }
        intent.getStringExtra(EXTRA_PRESET)?.let {
            editor.putString("demoPreset", it)
            prefChanged = true
        }
        if (prefChanged) {
            editor.commit()
        }

        currentTheme = prefs.getString("selectedTheme", "VW R Digital") ?: "VW R Digital"
        applyCarTheme(currentTheme)
        supportRequestWindowFeature(Window.FEATURE_NO_TITLE)
        super.onCreate(savedInstanceState)

        window.decorView.setBackgroundColor(Color.parseColor("#090C12"))
        setContentView(R.layout.activity_car_live_host)
        supportActionBar?.hide()

        val rootView = findViewById<View>(R.id.liveCarRoot)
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

        fragmentContainer = findViewById(R.id.liveCarFragmentContainer)
        sideCards = findViewById(R.id.liveCoolwalkSideCards)
        btnSplit = findViewById(R.id.btnLiveToggleSplit)

        applyCarBackground()

        splitMode = savedInstanceState?.getBoolean("splitMode")
            ?: (intent.getStringExtra(EXTRA_MODE) == "split")
        currentTab = savedInstanceState?.getString("currentTab")
            ?: (intent.getStringExtra(EXTRA_FRAGMENT) ?: "dashboard")
        updateSplitUi()

        findViewById<Button>(R.id.btnLiveBack).setOnClickListener { finish() }

        btnSplit.setOnClickListener {
            splitMode = !splitMode
            updateSplitUi()
        }

        findViewById<Button>(R.id.btnTabDashboard).setOnClickListener { switchFragment("dashboard") }
        findViewById<Button>(R.id.btnTabStopwatch).setOnClickListener { switchFragment("stopwatch") }
        findViewById<Button>(R.id.btnTabReadings).setOnClickListener { switchFragment("readings") }

        findViewById<Button>(R.id.btnLiveThemeVwR).setOnClickListener { switchTheme("VW R Digital") }
        findViewById<Button>(R.id.btnLiveThemeAudi).setOnClickListener { switchTheme("Audi Virtual Cockpit") }
        findViewById<Button>(R.id.btnLiveThemeDay).setOnClickListener { switchTheme("Daylight") }

        findViewById<Button>(R.id.btnLiveAlarm).setOnClickListener {
            val next = !prefs.getBoolean("demoOverheatActive", false)
            prefs.edit()
                .putBoolean("demoModeActive", true)
                .putBoolean("demoOverheatActive", next)
                .apply()
        }

        if (savedInstanceState == null || supportFragmentManager.findFragmentById(R.id.liveCarFragmentContainer) == null) {
            switchFragment(currentTab)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("splitMode", splitMode)
        outState.putString("currentTab", currentTab)
        super.onSaveInstanceState(outState)
    }

    private fun updateSplitUi() {
        sideCards.visibility = if (splitMode) View.VISIBLE else View.GONE
        btnSplit.setText(if (splitMode) R.string.coolwalk_mode_full else R.string.coolwalk_mode_split)
    }

    private fun switchFragment(tab: String) {
        currentTab = tab
        val fragment: Fragment = when (tab) {
            "stopwatch" -> StopwatchFragment()
            "readings" -> ReadingsViewFragment()
            else -> DashboardFragment()
        }
        supportFragmentManager.beginTransaction()
            .replace(R.id.liveCarFragmentContainer, fragment, tab)
            .commit()
    }

    private fun switchTheme(themeName: String) {
        prefs.edit().putString("selectedTheme", themeName).commit()
        intent.putExtra(EXTRA_THEME, themeName)
        recreate()
    }

    private fun applyCarBackground() {
        val selectedBg = prefs.getString("selectedBackground", "Black") ?: "Black"
        val customBgId = resources.getIdentifier(selectedBg, "drawable", packageName)
        if (customBgId != 0 && selectedBg != "Black" && selectedBg != "background_incar_black" && currentTheme != "Daylight") {
            fragmentContainer.setBackgroundResource(customBgId)
            return
        }
        val bgRes = when {
            currentTheme == "Daylight" -> R.drawable.bg_cockpit_daylight
            currentTheme.contains("Audi", ignoreCase = true) -> R.drawable.bg_cockpit_audi
            currentTheme.contains("Skoda", ignoreCase = true) -> R.drawable.bg_cockpit_skoda
            currentTheme.contains("GTI", ignoreCase = true) ||
                currentTheme.contains("Cupra", ignoreCase = true) ||
                currentTheme.contains("Clubsport", ignoreCase = true) -> R.drawable.bg_cockpit_gti
            currentTheme.contains("Minimalistic", ignoreCase = true) ||
                currentTheme.contains("Dark", ignoreCase = true) -> R.drawable.bg_cockpit_dark
            else -> R.drawable.bg_cockpit_vwr
        }
        fragmentContainer.setBackgroundResource(bgRes)
    }

    private fun applyCarTheme(themeName: String) {
        when (themeName) {
            "VW R Digital" -> setTheme(R.style.AppTheme_VWRDigital)
            "Daylight" -> setTheme(R.style.AppTheme_Daylight)
            "VW GTI" -> setTheme(R.style.AppTheme_VolkswagenGTI)
            "VW R/GTE" -> setTheme(R.style.AppTheme_VolkswagenGTE)
            "VW" -> setTheme(R.style.AppTheme_Volkswagen)
            "VW MIB2" -> setTheme(R.style.AppTheme_VolkswagenMIB2)
            "VW AID" -> setTheme(R.style.AppTheme_VolkswagenAID)
            "Seat Cupra" -> setTheme(R.style.AppTheme_SeatCupra)
            "Cupra Division" -> setTheme(R.style.AppTheme_Cupra)
            "Audi TT" -> setTheme(R.style.AppTheme_AudiTT)
            "Seat" -> setTheme(R.style.AppTheme_Seat)
            "Skoda" -> setTheme(R.style.AppTheme_Skoda)
            "Skoda ONE" -> setTheme(R.style.AppTheme_SkodaOneApp)
            "Skoda vRS" -> setTheme(R.style.AppTheme_SkodavRS)
            "Skoda Virtual Cockpit" -> setTheme(R.style.AppTheme_SkodaVC)
            "Audi" -> setTheme(R.style.AppTheme_Audi)
            "Audi Virtual Cockpit" -> setTheme(R.style.AppTheme_AudiVC)
            "Clubsport" -> setTheme(R.style.AppTheme_Clubsport)
            "Minimalistic" -> setTheme(R.style.AppTheme_Minimalistic)
            "Test" -> setTheme(R.style.AppTheme_Testing)
            "Dark" -> setTheme(R.style.AppTheme_Dark)
            "Mustang GT" -> setTheme(R.style.AppTheme_Ford)
            "BMW" -> setTheme(R.style.AppTheme_BMW)
            else -> setTheme(R.style.AppTheme_VWRDigital)
        }
    }
}
