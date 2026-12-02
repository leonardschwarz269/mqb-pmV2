package com.mqbcoding.stats

import com.mqbcoding.stats.ui.ModernArcGaugeView
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModernArcGaugePeakTest {

    @Test
    fun peakNotDrawnWhenMaxValuesDisabled() {
        // maxValuesActive=false -> showPeak=false -> метка не рисуется
        assertFalse(ModernArcGaugeView.shouldDrawPeak(false, 81f, 50f, 150f))
    }

    @Test
    fun peakDrawnWhenMaxValuesEnabledAndPeakAboveCurrent() {
        assertTrue(ModernArcGaugeView.shouldDrawPeak(true, 81f, 50f, 150f))
    }

    @Test
    fun peakNotDrawnWhenPeakNotAboveCurrentOrOutOfRange() {
        assertFalse(ModernArcGaugeView.shouldDrawPeak(true, 40f, 50f, 150f))
        assertFalse(ModernArcGaugeView.shouldDrawPeak(true, 1000f, 50f, 150f))
        assertFalse(ModernArcGaugeView.shouldDrawPeak(true, Float.NaN, 50f, 150f))
    }
}
