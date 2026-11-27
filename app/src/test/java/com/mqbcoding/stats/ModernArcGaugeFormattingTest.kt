package com.mqbcoding.stats

import com.mqbcoding.stats.ui.ModernArcGaugeView
import org.junit.Assert.assertEquals
import org.junit.Test

class ModernArcGaugeFormattingTest {

    @Test
    fun normalizeProgressClampsAndHandlesInvalid() {
        assertEquals(0f, ModernArcGaugeView.normalizeProgress(-5f, 0f, 150f), 0.0001f)
        assertEquals(0.5f, ModernArcGaugeView.normalizeProgress(75f, 0f, 150f), 0.0001f)
        assertEquals(1f, ModernArcGaugeView.normalizeProgress(200f, 0f, 150f), 0.0001f)
        assertEquals(0f, ModernArcGaugeView.normalizeProgress(Float.NaN, 0f, 100f), 0.0001f)
        assertEquals(0f, ModernArcGaugeView.normalizeProgress(10f, 10f, 10f), 0.0001f)
    }

    @Test
    fun formatGaugeValueRespectsDecimals() {
        assertEquals("101", ModernArcGaugeView.formatGaugeValue(101.4f, 0))
        assertEquals("14.1", ModernArcGaugeView.formatGaugeValue(14.14f, 1))
        assertEquals("1.42", ModernArcGaugeView.formatGaugeValue(1.423f, 2))
        assertEquals("0", ModernArcGaugeView.formatGaugeValue(Float.POSITIVE_INFINITY, 2))
    }
}
