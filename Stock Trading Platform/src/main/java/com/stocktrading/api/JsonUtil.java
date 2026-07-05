package com.stocktrading.api;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lightweight JSON string-builder utility.
 * Avoids any external dependency — builds JSON by string concatenation.
 */
public final class JsonUtil {

    private JsonUtil() {}

    /** Escapes and quotes a string value. */
    public static String str(String value) {
        if (value == null) return "null";
        return "\"" + value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t")
                + "\"";
    }

    /** Formats a double to 2 decimal places. */
    public static String num(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) return "0";
        return String.format("%.2f", value);
    }

    /** Formats a long number. */
    public static String num(long value) { return String.valueOf(value); }

    /** Formats an int number. */
    public static String num(int value)  { return String.valueOf(value); }

    /** Boolean literal. */
    public static String bool(boolean value) { return String.valueOf(value); }

    /** Builds a JSON key-value field: "key": valueJson */
    public static String field(String key, String valueJson) {
        return "\"" + key + "\":" + valueJson;
    }

    /** Builds a JSON object from fields. */
    public static String obj(String... fields) {
        return "{" + String.join(",", fields) + "}";
    }

    /** Builds a JSON array from a list of JSON strings. */
    public static String arr(List<String> items) {
        return "[" + String.join(",", items) + "]";
    }

    /** Standard error response. */
    public static String error(String message) {
        return obj(field("success", bool(false)), field("message", str(message)));
    }

    /**
     * Very simple flat JSON parser — handles string and number values at top level only.
     * Sufficient for all incoming API request bodies in this application.
     */
    public static Map<String, String> parse(String json) {
        Map<String, String> result = new LinkedHashMap<>();
        if (json == null || json.isBlank()) return result;
        // Match "key": "value"  OR  "key": number
        Matcher m = Pattern.compile("\"([^\"]+)\"\\s*:\\s*(?:\"([^\"]*)\"|(-?\\d+(?:\\.\\d+)?(?:[eE][+-]?\\d+)?))").matcher(json);
        while (m.find()) {
            String key   = m.group(1);
            String value = m.group(2) != null ? m.group(2) : m.group(3);
            if (key != null && value != null) result.put(key, value);
        }
        return result;
    }
}
