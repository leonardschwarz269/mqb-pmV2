package com.mqbcoding.stats;

import java.util.HashMap;
import java.util.Map;

/**
 * Безопасная нормализация телеметрии: провайдер может прислать Float, Double,
 * String или null, а код UI исторически ожидает Float и иначе падает с CCE.
 */
final class TelemetryNumbers {

    private TelemetryNumbers() {
    }

    static float safeFloat(Object value, float fallback) {
        Float parsed = asFloat(value);
        return parsed == null ? fallback : parsed;
    }

    static Float asFloat(Object value) {
        if (value instanceof Number) {
            return ((Number) value).floatValue();
        }
        if (value instanceof String) {
            try {
                return Float.parseFloat((String) value);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    /**
     * Приводит только Number к Float на входе. Строки НЕ трогаем: поля вроде
     * currentGear, recommendedGear и Nav_*.Housenumber читаются как String,
     * и их приведение к Float ломает UI.
     */
    static Map<String, Object> normalize(Map<String, Object> values) {
        Map<String, Object> result = new HashMap<>();
        if (values == null) {
            return result;
        }
        result.putAll(values);
        for (Map.Entry<String, Object> entry : result.entrySet()) {
            Object value = entry.getValue();
            if (value instanceof Number && !(value instanceof Float)) {
                entry.setValue(((Number) value).floatValue());
            }
        }
        return result;
    }
}
