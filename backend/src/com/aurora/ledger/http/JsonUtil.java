package com.aurora.ledger.http;

/**
 * Lightweight, zero-dependency JSON helper utility for API response serialization.
 */
public final class JsonUtil {

    private JsonUtil() {
    }

    /**
     * Safely escapes a string for JSON inclusion.
     */
    public static String escape(String s) {
        if (s == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\b':
                    sb.append("\\b");
                    break;
                case '\f':
                    sb.append("\\f");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < ' ') {
                        String t = "000" + Integer.toHexString(c);
                        sb.append("\\u").append(t.substring(t.length() - 4));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }

    /**
     * Formats a JSON string property: "key": "value"
     */
    public static String stringProp(String key, String value) {
        if (value == null) {
            return "\"" + escape(key) + "\": null";
        }
        return "\"" + escape(key) + "\": \"" + escape(value) + "\"";
    }

    /**
     * Formats a JSON numeric property: "key": 123
     */
    public static String numProp(String key, long value) {
        return "\"" + escape(key) + "\": " + value;
    }

    /**
     * Formats a JSON boolean property: "key": true
     */
    public static String boolProp(String key, boolean value) {
        return "\"" + escape(key) + "\": " + (value ? "true" : "false");
    }
}
