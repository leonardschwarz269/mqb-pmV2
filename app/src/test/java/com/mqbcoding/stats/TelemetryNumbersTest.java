package com.mqbcoding.stats;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.Test;

/** UI исторически читает телеметрию как Float; провайдер может прислать Double/String. */
public class TelemetryNumbersTest {

    @Test
    public void normalizeConvertsNumericValuesToStringSafeFloats() {
        Map<String, Object> input = new HashMap<>();
        input.put("engineSpeed", Double.valueOf(123.5));
        input.put("currentGear", "4");
        input.put("vehicleSpeed.unit", "mph");
        input.put("reverseGear.engaged", Boolean.TRUE);

        Map<String, Object> result = TelemetryNumbers.normalize(input);

        assertTrue(result.get("engineSpeed") instanceof Float);
        assertEquals(123.5f, (Float) result.get("engineSpeed"), 0.001f);
        // Строки должны остаться строками: currentGear/recommendedGear/Nav_* читаются как String.
        assertEquals("4", result.get("currentGear"));
        assertTrue(result.get("currentGear") instanceof String);
        assertEquals("mph", result.get("vehicleSpeed.unit"));
        assertEquals(Boolean.TRUE, result.get("reverseGear.engaged"));
    }

    @Test
    public void normalizeHandlesNull() {
        assertTrue(TelemetryNumbers.normalize(null).isEmpty());
    }

    @Test
    public void asFloatKeepsNullForNonNumericValues() {
        assertNull(TelemetryNumbers.asFloat(null));
        assertNull(TelemetryNumbers.asFloat("n/a"));
        assertNull(TelemetryNumbers.asFloat(Boolean.TRUE));
        assertEquals(11.8f, TelemetryNumbers.asFloat("11.8"), 0.001f);
    }
}
