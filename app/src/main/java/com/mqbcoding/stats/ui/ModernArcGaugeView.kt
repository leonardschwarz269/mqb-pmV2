package com.mqbcoding.stats.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Modern Coolwalk Digital Cockpit 270-degree arc gauge with glowing active sweep,
 * crisp tabular typography, subtle inner tick marks, peak marker, and alert tinting.
 */
class ModernArcGaugeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    data class Palette(
        val accent: Int,
        val glow: Int,
        val track: Int,
        val tick: Int,
        val textPrimary: Int,
        val textSecondary: Int,
        val textMuted: Int,
        val innerFill: Int
    )

    private var themeName: String = "VW R Digital"
    private var currentValue: Float = 0f
    private var minValue: Float = 0f
    private var maxValue: Float = 100f
    private var peakValue: Float? = null
    private var decimals: Int = 0
    private var labelText: String = ""
    private var unitText: String = ""
    private var peakText: String = ""
    private var customValueText: String? = null
    private var isAlert: Boolean = false
    private var showPeak: Boolean = false
    private var showInnerTicks: Boolean = true

    private val bgCirclePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        fontFeatureSettings = "tnum"
    }
    private val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val peakPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        fontFeatureSettings = "tnum"
    }
    private val arcRect = RectF()

    fun setThemeName(name: String?) {
        themeName = name ?: "VW R Digital"
        invalidate()
    }

    fun setCustomTypeface(numeralTypeface: Typeface?, labelTypeface: Typeface? = null) {
        valuePaint.typeface = numeralTypeface ?: Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        valuePaint.fontFeatureSettings = "tnum"
        if (labelTypeface != null) {
            unitPaint.typeface = labelTypeface
            labelPaint.typeface = labelTypeface
            peakPaint.typeface = labelTypeface
        }
        invalidate()
    }

    fun setRange(min: Float, max: Float, valueDecimals: Int) {
        minValue = min
        maxValue = if (max > min) max else min + 1f
        decimals = valueDecimals.coerceIn(0, 2)
        invalidate()
    }

    fun setReading(
        value: Float,
        unit: String,
        label: String,
        peakFormatted: String = "",
        peakRaw: Float? = null,
        alert: Boolean = false
    ) {
        currentValue = value
        unitText = unit
        labelText = label
        peakText = peakFormatted
        peakValue = peakRaw
        isAlert = alert
        customValueText = null
        invalidate()
    }

    fun setStopwatchReading(
        value: Float,
        centerMain: String,
        subLabel: String,
        bottomLabel: String = ""
    ) {
        minValue = 0f
        maxValue = 60f
        currentValue = value
        customValueText = centerMain
        unitText = subLabel
        labelText = bottomLabel
        peakText = ""
        peakValue = null
        isAlert = false
        invalidate()
    }

    fun setAlert(alert: Boolean) {
        if (isAlert != alert) {
            isAlert = alert
            invalidate()
        }
    }

    /** Показывать ли максимум (peak-метку и строку «макс.»), управляется настройкой maxValuesActive. */
    fun setShowPeak(show: Boolean) {
        if (showPeak != show) {
            showPeak = show
            invalidate()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val p = paletteFor(themeName)
        val cx = w / 2f
        val cy = h * 0.47f
        val availW = w - paddingLeft - paddingRight
        val availH = h - paddingTop - paddingBottom
        val radius = min(availW, availH) * 0.39f
        if (radius <= 8f) return

        // Slightly thinner arc leaves more room for readable readouts and small icons.
        val strokeW = (radius * 0.115f).coerceIn(8f, 18f)
        val activeColor = if (isAlert) Color.parseColor("#EF4444") else p.accent
        val glowColor = if (isAlert) Color.parseColor("#44EF4444") else p.glow

        bgCirclePaint.color = p.innerFill
        canvas.drawCircle(cx, cy, radius, bgCirclePaint)

        arcRect.set(cx - radius, cy - radius, cx + radius, cy + radius)
        trackPaint.color = p.track
        trackPaint.strokeWidth = strokeW
        canvas.drawArc(arcRect, 135f, 270f, false, trackPaint)

        // Subtle inner tick marks inside the ring
        if (showInnerTicks) {
            tickPaint.color = p.tick
            tickPaint.strokeWidth = (strokeW * 0.16f).coerceAtLeast(1.5f)
            val tickOuter = radius - strokeW * 0.68f
            val tickInner = tickOuter - radius * 0.065f
            val tickCount = 24
            for (i in 0..tickCount) {
                val deg = 135.0 + (270.0 * i / tickCount)
                val rad = Math.toRadians(deg)
                val cosA = cos(rad).toFloat()
                val sinA = sin(rad).toFloat()
                canvas.drawLine(
                    cx + tickInner * cosA,
                    cy + tickInner * sinA,
                    cx + tickOuter * cosA,
                    cy + tickOuter * sinA,
                    tickPaint
                )
            }
        }

        val ratio = normalizeProgress(currentValue, minValue, maxValue)
        val sweep = (ratio * 270f).coerceIn(6f, 270f)

        // Soft outer glow + crisp active arc
        glowPaint.color = glowColor
        glowPaint.strokeWidth = strokeW * 1.25f
        canvas.drawArc(arcRect, 135f, sweep, false, glowPaint)

        arcPaint.color = activeColor
        arcPaint.strokeWidth = strokeW
        canvas.drawArc(arcRect, 135f, sweep, false, arcPaint)

        // Peak marker dot along ring (только при включённом показе максимумов)
        peakValue?.let { pv ->
            if (shouldDrawPeak(showPeak, pv, currentValue, maxValue)) {
                val peakRatio = normalizeProgress(pv, minValue, maxValue)
                val peakRad = Math.toRadians((135f + peakRatio * 270f).toDouble())
                dotPaint.color = if (isAlert) Color.parseColor("#FCA5A5") else p.textSecondary
                dotPaint.alpha = 180
                canvas.drawCircle(
                    cx + radius * cos(peakRad).toFloat(),
                    cy + radius * sin(peakRad).toFloat(),
                    strokeW * 0.28f,
                    dotPaint
                )
                dotPaint.alpha = 255
            }
        }

        // Bright active tip dot
        val endRad = Math.toRadians((135f + sweep).toDouble())
        dotPaint.color = Color.WHITE
        canvas.drawCircle(
            cx + radius * cos(endRad).toFloat(),
            cy + radius * sin(endRad).toFloat(),
            strokeW * 0.34f,
            dotPaint
        )

        // Primary numeric readout
        val mainStr = customValueText ?: formatGaugeValue(currentValue, decimals)
        var valueSize = radius * 0.54f
        valuePaint.textSize = valueSize
        val maxTextWidth = radius * 1.30f
        val measured = valuePaint.measureText(mainStr)
        if (measured > maxTextWidth && measured > 0f) {
            valueSize *= (maxTextWidth / measured)
            valuePaint.textSize = valueSize
        }
        valuePaint.color = if (isAlert) Color.parseColor("#F87171") else p.textPrimary
        val valueY = if (unitText.isNotEmpty()) cy + valueSize * 0.24f else cy + valueSize * 0.34f
        canvas.drawText(mainStr, cx, valueY, valuePaint)

        // Unit directly under value
        if (unitText.isNotEmpty()) {
            val unitSize = radius * 0.20f
            unitPaint.textSize = unitSize
            unitPaint.color = p.textSecondary
            canvas.drawText(unitText, cx, valueY + unitSize * 1.35f, unitPaint)
        }

        // Parameter label seated in the 90-degree bottom opening + peak line below it
        if (labelText.isNotEmpty()) {
            var lblSize = radius * 0.20f
            labelPaint.textSize = lblSize
            val maxLblW = radius * 1.75f
            val lblW = labelPaint.measureText(labelText)
            if (lblW > maxLblW && lblW > 0f) {
                lblSize *= (maxLblW / lblW)
                labelPaint.textSize = lblSize
            }
            labelPaint.color = p.textPrimary
            val labelY = cy + radius * 0.86f
            canvas.drawText(labelText, cx, labelY, labelPaint)

            if (peakText.isNotEmpty() && showPeak) {
                val peakSize = radius * 0.145f
                peakPaint.textSize = peakSize
                peakPaint.color = p.textMuted
                canvas.drawText(peakText, cx, labelY + peakSize * 1.32f, peakPaint)
            }
        }
    }

    companion object {
        @JvmStatic
        fun normalizeProgress(value: Float, min: Float, max: Float): Float {
            if (value.isNaN() || value.isInfinite() || max <= min) return 0f
            return ((value - min) / (max - min)).coerceIn(0f, 1f)
        }

        /**
         * Рисовать ли peak-метку на кольце. Управляется настройкой maxValuesActive (showPeak):
         * при выключенном показе максимумов метка не рисуется. Метка только если пик выше текущего
         * и не далеко за пределом шкалы.
         */
        @JvmStatic
        fun shouldDrawPeak(showPeak: Boolean, peakValue: Float, currentValue: Float, maxValue: Float): Boolean {
            if (!showPeak) return false
            if (peakValue.isNaN() || peakValue.isInfinite()) return false
            return peakValue > currentValue && peakValue <= maxValue * 1.05f
        }

        @JvmStatic
        fun formatGaugeValue(value: Float, decimals: Int): String {
            if (value.isNaN() || value.isInfinite()) return "0"
            return when (decimals) {
                0 -> value.roundToInt().toString()
                1 -> String.format(Locale.US, "%.1f", value)
                else -> String.format(Locale.US, "%.2f", value)
            }
        }

        @JvmStatic
        fun paletteFor(name: String): Palette {
            return when {
                name.contains("GTI", ignoreCase = true) ||
                    name.contains("Cupra", ignoreCase = true) ||
                    name.contains("Clubsport", ignoreCase = true) ->
                    Palette(
                        accent = Color.parseColor("#F43F5E"),
                        glow = Color.parseColor("#3AF43F5E"),
                        track = Color.parseColor("#2AFFFFFF"),
                        tick = Color.parseColor("#38FFFFFF"),
                        textPrimary = Color.parseColor("#FAFAFA"),
                        textSecondary = Color.parseColor("#E2B4BE"),
                        textMuted = Color.parseColor("#9C7C85"),
                        innerFill = Color.parseColor("#30101826")
                    )
                name.contains("Audi", ignoreCase = true) ->
                    Palette(
                        accent = Color.parseColor("#EF4444"),
                        glow = Color.parseColor("#3AEF4444"),
                        track = Color.parseColor("#26FFFFFF"),
                        tick = Color.parseColor("#36FFFFFF"),
                        textPrimary = Color.parseColor("#F9FAFB"),
                        textSecondary = Color.parseColor("#C7CDD6"),
                        textMuted = Color.parseColor("#8D96A5"),
                        innerFill = Color.parseColor("#380B0C0E")
                    )
                name.contains("Skoda", ignoreCase = true) ->
                    Palette(
                        accent = Color.parseColor("#4ADE80"),
                        glow = Color.parseColor("#384ADE80"),
                        track = Color.parseColor("#26FFFFFF"),
                        tick = Color.parseColor("#36FFFFFF"),
                        textPrimary = Color.parseColor("#F5FBF7"),
                        textSecondary = Color.parseColor("#B4D6BE"),
                        textMuted = Color.parseColor("#7FA38B"),
                        innerFill = Color.parseColor("#3209120D")
                    )
                name.contains("Daylight", ignoreCase = true) ->
                    Palette(
                        accent = Color.parseColor("#1D6FE8"),
                        glow = Color.parseColor("#2E1D6FE8"),
                        track = Color.parseColor("#240F172A"),
                        tick = Color.parseColor("#2E0F172A"),
                        textPrimary = Color.parseColor("#0F172A"),
                        textSecondary = Color.parseColor("#334155"),
                        textMuted = Color.parseColor("#64748B"),
                        innerFill = Color.parseColor("#B8FFFFFF")
                    )
                name.contains("Minimalistic", ignoreCase = true) ||
                    name.contains("Dark", ignoreCase = true) ->
                    Palette(
                        accent = Color.parseColor("#E2E8F0"),
                        glow = Color.parseColor("#2EE2E8F0"),
                        track = Color.parseColor("#24FFFFFF"),
                        tick = Color.parseColor("#32FFFFFF"),
                        textPrimary = Color.parseColor("#F8FAFC"),
                        textSecondary = Color.parseColor("#CBD5E1"),
                        textMuted = Color.parseColor("#8492A6"),
                        innerFill = Color.parseColor("#32090B10")
                    )
                else ->
                    Palette(
                        accent = Color.parseColor("#3B9EFF"),
                        glow = Color.parseColor("#3B3B9EFF"),
                        track = Color.parseColor("#26FFFFFF"),
                        tick = Color.parseColor("#38FFFFFF"),
                        textPrimary = Color.parseColor("#F8FAFC"),
                        textSecondary = Color.parseColor("#B6C8E4"),
                        textMuted = Color.parseColor("#8094B3"),
                        innerFill = Color.parseColor("#30090E18")
                    )
            }
        }
    }
}
