package com.mqbcoding.stats.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import com.mqbcoding.stats.R
import com.mqbcoding.stats.telemetry.AlarmMonitor
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * High-contrast Canvas dashboard preview used both in Phone Settings live preview
 * and in CoolwalkPreviewActivity. Renders 3 responsive circular arc gauges + telemetry bar + alarm banner.
 */
class DashboardPreviewView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    data class ThemePalette(
        val bgStart: Int,
        val bgEnd: Int,
        val accent: Int,
        val accentSecondary: Int,
        val track: Int,
        val textPrimary: Int,
        val textSecondary: Int,
        val badgeBg: Int
    )

    private var themeName: String = "VW R Digital"
    private var sourceLabel: String = context.getString(R.string.source_badge_demo)
    private var oilTemp: Float = 101f
    private var oilPeak: Float = 104f
    private var boostBar: Float = 1.42f
    private var boostPeak: Float = 1.58f
    private var dsgTemp: Float = 86f
    private var dsgPeak: Float = 89f
    private var coolantTemp: Float = 91f
    private var batteryVoltage: Float = 14.1f
    private var gearText: String = "S3"
    private var oilThreshold: Float = AlarmMonitor.DEFAULT_OIL_OVERHEAT_C
    private var batteryThreshold: Float = AlarmMonitor.DEFAULT_BATTERY_LOW_V
    private var alarmEnabled: Boolean = true
    private var compactMode: Boolean = false

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val subTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    private val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val arcRect = RectF()
    private val badgeRect = RectF()

    fun setCompactMode(compact: Boolean) {
        compactMode = compact
        invalidate()
    }

    fun setThemeName(theme: String) {
        themeName = theme
        invalidate()
    }

    fun setSourceLabel(label: String) {
        sourceLabel = label
        invalidate()
    }

    fun setThresholds(oilC: Float, batteryV: Float, enabled: Boolean) {
        oilThreshold = oilC
        batteryThreshold = batteryV
        alarmEnabled = enabled
        invalidate()
    }

    fun updateFromMeasurements(values: Map<String, Any>) {
        (values["oilTemperature"] as? Number)?.toFloat()?.let {
            oilTemp = it
            if (it > oilPeak) oilPeak = it
        }
        (values["relChargingAirPressure"] as? Number)?.toFloat()?.let {
            boostBar = it
            if (it > boostPeak) boostPeak = it
        }
        (values["gearboxOilTemperature"] as? Number)?.toFloat()?.let {
            dsgTemp = it
            if (it > dsgPeak) dsgPeak = it
        }
        (values["coolantTemperature"] as? Number)?.toFloat()?.let { coolantTemp = it }
        (values["batteryVoltage"] as? Number)?.toFloat()?.let { batteryVoltage = it }
        (values["currentGear"] as? String)?.let { gearText = it }
        invalidate()
    }

    fun resetPeaks() {
        oilPeak = oilTemp
        boostPeak = boostBar
        dsgPeak = dsgTemp
        invalidate()
    }

    private fun paletteFor(name: String): ThemePalette {
        return when {
            name.contains("GTI", ignoreCase = true) || name.contains("Cupra", ignoreCase = true) ->
                ThemePalette(
                    bgStart = Color.parseColor("#281016"),
                    bgEnd = Color.parseColor("#0D0A0C"),
                    accent = Color.parseColor("#F43F5E"),
                    accentSecondary = Color.parseColor("#FB7185"),
                    track = Color.parseColor("#26FFFFFF"),
                    textPrimary = Color.parseColor("#FAFAFA"),
                    textSecondary = Color.parseColor("#D4B2B8"),
                    badgeBg = Color.parseColor("#3B131B")
                )
            name.contains("Audi", ignoreCase = true) ->
                ThemePalette(
                    bgStart = Color.parseColor("#22252B"),
                    bgEnd = Color.parseColor("#0B0C0E"),
                    accent = Color.parseColor("#EF4444"),
                    accentSecondary = Color.parseColor("#E5E7EB"),
                    track = Color.parseColor("#24FFFFFF"),
                    textPrimary = Color.parseColor("#F9FAFB"),
                    textSecondary = Color.parseColor("#B6BCC7"),
                    badgeBg = Color.parseColor("#311518")
                )
            name.contains("Skoda", ignoreCase = true) ->
                ThemePalette(
                    bgStart = Color.parseColor("#11281B"),
                    bgEnd = Color.parseColor("#09100C"),
                    accent = Color.parseColor("#4ADE80"),
                    accentSecondary = Color.parseColor("#A3E635"),
                    track = Color.parseColor("#24FFFFFF"),
                    textPrimary = Color.parseColor("#F5FBF7"),
                    textSecondary = Color.parseColor("#A8C7B3"),
                    badgeBg = Color.parseColor("#13311F")
                )
            name.contains("Minimalistic", ignoreCase = true) || name.contains("Dark", ignoreCase = true) ->
                ThemePalette(
                    bgStart = Color.parseColor("#14171E"),
                    bgEnd = Color.parseColor("#090A0D"),
                    accent = Color.parseColor("#E2E8F0"),
                    accentSecondary = Color.parseColor("#94A3B8"),
                    track = Color.parseColor("#22FFFFFF"),
                    textPrimary = Color.parseColor("#F8FAFC"),
                    textSecondary = Color.parseColor("#9EA9BA"),
                    badgeBg = Color.parseColor("#1E2430")
                )
            name.contains("Daylight", ignoreCase = true) ->
                ThemePalette(
                    bgStart = Color.parseColor("#EEF3F9"),
                    bgEnd = Color.parseColor("#DCE6F2"),
                    accent = Color.parseColor("#1D6FE8"),
                    accentSecondary = Color.parseColor("#0284C7"),
                    track = Color.parseColor("#220F172A"),
                    textPrimary = Color.parseColor("#0F172A"),
                    textSecondary = Color.parseColor("#475569"),
                    badgeBg = Color.parseColor("#DCEAFE")
                )
            else ->
                ThemePalette(
                    bgStart = Color.parseColor("#14233C"),
                    bgEnd = Color.parseColor("#090E18"),
                    accent = Color.parseColor("#3B9EFF"),
                    accentSecondary = Color.parseColor("#60C5FF"),
                    track = Color.parseColor("#24FFFFFF"),
                    textPrimary = Color.parseColor("#F8FAFC"),
                    textSecondary = Color.parseColor("#A9BBD6"),
                    badgeBg = Color.parseColor("#122847")
                )
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val p = paletteFor(themeName)
        val density = resources.displayMetrics.density
        val padH = 14f * density
        val padV = 10f * density
        val corner = 14f * density

        // Card background
        bgPaint.color = p.bgEnd
        badgeRect.set(0f, 0f, w, h)
        canvas.drawRoundRect(badgeRect, corner, corner, bgPaint)
        bgPaint.color = p.bgStart
        bgPaint.alpha = 180
        canvas.drawRoundRect(badgeRect, corner, corner, bgPaint)
        bgPaint.alpha = 255

        // Topbar
        val topY = padV + 14f * density
        textPaint.color = p.textPrimary
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = (if (compactMode) 12f else 14f) * density
        val title = context.getString(R.string.app_name)
        canvas.drawText(title, padH, topY, textPaint)

        val titleWidth = textPaint.measureText(title)
        subTextPaint.textSize = (if (compactMode) 9.5f else 11f) * density
        subTextPaint.textAlign = Paint.Align.LEFT
        val pillW = subTextPaint.measureText(sourceLabel) + 14f * density
        val pillH = 18f * density
        val pillLeft = padH + titleWidth + 8f * density

        // Right topbar metrics: Gear badge + Coolant + Battery
        val gearW = 26f * density
        val gearH = 18f * density
        val gearRight = w - padH
        val pillFits = pillLeft + pillW < gearRight - gearW - 6f * density
        if (pillFits) {
            badgePaint.color = p.badgeBg
            badgeRect.set(pillLeft, topY - 13f * density, pillLeft + pillW, topY - 13f * density + pillH)
            canvas.drawRoundRect(badgeRect, pillH / 2f, pillH / 2f, badgePaint)
            subTextPaint.color = p.accent
            canvas.drawText(sourceLabel, pillLeft + 7f * density, topY - 1f * density, subTextPaint)
        }

        badgePaint.color = p.accent
        badgeRect.set(gearRight - gearW, topY - 13f * density, gearRight, topY - 13f * density + gearH)
        canvas.drawRoundRect(badgeRect, 5f * density, 5f * density, badgePaint)
        textPaint.color = if (p.accent == Color.parseColor("#E2E8F0")) Color.BLACK else Color.WHITE
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = 10.5f * density
        canvas.drawText(gearText, gearRight - gearW / 2f, topY - 0.5f * density, textPaint)

        val rightText = String.format(
            Locale.US,
            "%s %.0f°C  %s %.1f%s",
            context.getString(R.string.label_coolant_short),
            coolantTemp,
            context.getString(R.string.label_battery_short),
            batteryVoltage,
            context.getString(R.string.unit_volt)
        )
        subTextPaint.color = p.textSecondary
        subTextPaint.textAlign = Paint.Align.RIGHT
        subTextPaint.textSize = (if (compactMode) 10f else 12f) * density
        val rightWidth = subTextPaint.measureText(rightText)
        val leftBoundary = if (pillFits) pillLeft + pillW + 8f * density else padH + titleWidth + 8f * density
        if (gearRight - gearW - 8f * density - rightWidth > leftBoundary) {
            canvas.drawText(rightText, gearRight - gearW - 8f * density, topY, subTextPaint)
        }

        var contentTop = topY + 10f * density

        // Alarm banner if critical
        val isOilCrit = alarmEnabled && oilTemp >= oilThreshold
        val isBatCrit = alarmEnabled && batteryVoltage < batteryThreshold
        if (isOilCrit || isBatCrit) {
            val bannerH = (if (compactMode) 22f else 28f) * density
            badgePaint.color = Color.parseColor("#C81E1E")
            badgeRect.set(padH, contentTop, w - padH, contentTop + bannerH)
            canvas.drawRoundRect(badgeRect, 7f * density, 7f * density, badgePaint)

            val msg = if (isOilCrit) {
                context.getString(R.string.alarm_oil_overheat_banner, oilTemp.toInt(), oilThreshold.toInt())
            } else {
                context.getString(R.string.alarm_battery_low_banner, batteryVoltage, batteryThreshold)
            }
            textPaint.color = Color.WHITE
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = (if (compactMode) 10f else 12f) * density
            canvas.drawText(msg, w / 2f, contentTop + bannerH * 0.68f, textPaint)
            contentTop += bannerH + 6f * density
        }

        // Three gauges
        val availH = h - contentTop - padV
        val colW = (w - padH * 2f) / 3f
        val radius = min(colW * 0.36f, availH * 0.33f)
        val cy = contentTop + availH * 0.43f

        drawGauge(
            canvas,
            padH + colW * 0.5f,
            cy,
            radius,
            oilTemp,
            40f,
            140f,
            oilPeak,
            String.format(Locale.US, "%.0f", oilTemp),
            "°C",
            context.getString(R.string.label_oil_short),
            String.format(Locale.US, "%s %.0f °C", context.getString(R.string.label_peak_prefix), oilPeak),
            isOilCrit,
            p,
            density
        )

        drawGauge(
            canvas,
            padH + colW * 1.5f,
            cy,
            radius,
            boostBar,
            -0.5f,
            2.0f,
            boostPeak,
            String.format(Locale.US, "%.2f", boostBar),
            context.getString(R.string.unit_bar),
            context.getString(R.string.label_boost_short),
            String.format(Locale.US, "%s %.2f %s", context.getString(R.string.label_peak_prefix), boostPeak, context.getString(R.string.unit_bar)),
            false,
            p,
            density
        )

        drawGauge(
            canvas,
            padH + colW * 2.5f,
            cy,
            radius,
            dsgTemp,
            30f,
            130f,
            dsgPeak,
            String.format(Locale.US, "%.0f", dsgTemp),
            "°C",
            context.getString(R.string.label_dsg_short),
            String.format(Locale.US, "%s %.0f °C", context.getString(R.string.label_peak_prefix), dsgPeak),
            false,
            p,
            density
        )
    }

    private fun drawGauge(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        value: Float,
        minVal: Float,
        maxVal: Float,
        peakVal: Float,
        valueText: String,
        unitText: String,
        labelText: String,
        peakText: String,
        isCritical: Boolean,
        p: ThemePalette,
        density: Float
    ) {
        if (radius <= 6f) return
        val stroke = (radius * 0.16f).coerceIn(4f * density, 11f * density)
        trackPaint.color = p.track
        trackPaint.strokeWidth = stroke
        arcPaint.color = if (isCritical) Color.parseColor("#EF4444") else p.accent
        arcPaint.strokeWidth = stroke

        val startAngle = 140f
        val sweep = 260f
        arcRect.set(cx - radius, cy - radius, cx + radius, cy + radius)
        canvas.drawArc(arcRect, startAngle, sweep, false, trackPaint)

        val ratio = ((value - minVal) / (maxVal - minVal)).coerceIn(0f, 1f)
        if (ratio > 0.01f) {
            canvas.drawArc(arcRect, startAngle, sweep * ratio, false, arcPaint)
        }

        // Ticks
        tickPaint.color = p.textSecondary
        tickPaint.strokeWidth = 1.2f * density
        for (i in 0..8) {
            val deg = startAngle + (sweep * i / 8f)
            val rad = Math.toRadians(deg.toDouble())
            val inner = radius - stroke * 1.1f
            val outer = radius - stroke * 0.65f
            tickPaint.alpha = if (i % 4 == 0) 170 else 80
            canvas.drawLine(
                cx + (inner * cos(rad)).toFloat(),
                cy + (inner * sin(rad)).toFloat(),
                cx + (outer * cos(rad)).toFloat(),
                cy + (outer * sin(rad)).toFloat(),
                tickPaint
            )
        }

        // Peak dot
        val peakRatio = ((peakVal - minVal) / (maxVal - minVal)).coerceIn(0f, 1f)
        val peakRad = Math.toRadians((startAngle + sweep * peakRatio).toDouble())
        badgePaint.color = if (isCritical) Color.parseColor("#FCA5A5") else p.accentSecondary
        canvas.drawCircle(
            cx + (radius * cos(peakRad)).toFloat(),
            cy + (radius * sin(peakRad)).toFloat(),
            stroke * 0.34f,
            badgePaint
        )

        // Value + unit
        textPaint.color = if (isCritical) Color.parseColor("#FCA5A5") else p.textPrimary
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = (radius * 0.44f).coerceAtLeast(11f * density)
        canvas.drawText(valueText, cx, cy + radius * 0.12f, textPaint)

        subTextPaint.color = p.textSecondary
        subTextPaint.textAlign = Paint.Align.CENTER
        subTextPaint.textSize = (radius * 0.22f).coerceAtLeast(8.5f * density)
        canvas.drawText(unitText, cx, cy + radius * 0.38f, subTextPaint)

        // Label below arc
        val labelSize = (radius * 0.22f).coerceIn(9.5f * density, 15f * density)
        val peakSize = (radius * 0.17f).coerceIn(8.5f * density, 12f * density)
        val labelY = cy + radius * 0.95f
        val peakY = labelY + peakSize * 1.38f

        textPaint.color = p.textPrimary
        textPaint.textSize = labelSize
        canvas.drawText(labelText, cx, labelY, textPaint)

        if (!compactMode && radius >= 26f * density) {
            subTextPaint.color = p.textSecondary
            subTextPaint.textSize = peakSize
            canvas.drawText(peakText, cx, peakY, subTextPaint)
        }
    }
}
