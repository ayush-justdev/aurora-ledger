package com.aurora.ledger.http;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lightweight, zero-dependency recursive-descent JSON parser for AURORA LEDGER.
 *
 * <p>Security & Operational Boundaries:
 * <ul>
 *   <li>Maximum Payload Size: 64 KB (65,536 characters) to prevent memory exhaustion attacks.</li>
 *   <li>Maximum Nesting Depth: 20 levels to prevent stack overflow DoS attacks.</li>
 *   <li>Strict Syntax Enforcement: Validates objects, arrays, strings with escape sequences,
 *       numeric literals, booleans, and null. Rejects malformed structures and trailing tokens.</li>
 * </ul>
 */
public final class SimpleJsonParser {

    public static final int MAX_PAYLOAD_SIZE = 64 * 1024; // 64 KB
    public static final int MAX_NESTING_DEPTH = 20;

    private final String src;
    private final int len;
    private int pos = 0;
    private int currentDepth = 0;

    private SimpleJsonParser(String src) {
        if (src == null) {
            throw new JsonParseException("Input JSON cannot be null", 0);
        }
        if (src.length() > MAX_PAYLOAD_SIZE) {
            throw new JsonParseException("Payload size (" + src.length() + " chars) exceeds maximum allowed limit of " + MAX_PAYLOAD_SIZE + " bytes", 0);
        }
        this.src = src;
        this.len = src.length();
    }

    /**
     * Parses a JSON string expecting a root JSON Object.
     *
     * @param json raw JSON string
     * @return Map representing the JSON object key-value pairs
     * @throws JsonParseException if parsing fails or root is not an object
     */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> parseObject(String json) throws JsonParseException {
        Object result = parse(json);
        if (!(result instanceof Map)) {
            throw new JsonParseException("Expected JSON Object at root, but found: " + (result == null ? "null" : result.getClass().getSimpleName()), 0);
        }
        return (Map<String, Object>) result;
    }

    /**
     * Parses a JSON string expecting a root JSON Array.
     *
     * @param json raw JSON string
     * @return List representing the JSON array elements
     * @throws JsonParseException if parsing fails or root is not an array
     */
    @SuppressWarnings("unchecked")
    public static List<Object> parseArray(String json) throws JsonParseException {
        Object result = parse(json);
        if (!(result instanceof List)) {
            throw new JsonParseException("Expected JSON Array at root, but found: " + (result == null ? "null" : result.getClass().getSimpleName()), 0);
        }
        return (List<Object>) result;
    }

    /**
     * Parses an arbitrary valid JSON document.
     *
     * @param json raw JSON string
     * @return parsed Java representation (Map, List, String, Number, Boolean, or null)
     * @throws JsonParseException on syntax violation, oversized payload, or depth overflow
     */
    public static Object parse(String json) throws JsonParseException {
        SimpleJsonParser parser = new SimpleJsonParser(json);
        parser.skipWhitespace();
        if (parser.pos >= parser.len) {
            throw new JsonParseException("Empty JSON input", 0);
        }

        Object value = parser.parseValue();
        parser.skipWhitespace();

        if (parser.pos < parser.len) {
            throw new JsonParseException("Unexpected trailing character '" + parser.src.charAt(parser.pos) + "' at position " + parser.pos, parser.pos);
        }

        return value;
    }

    private Object parseValue() {
        skipWhitespace();
        if (pos >= len) {
            throw new JsonParseException("Unexpected end of input while expecting JSON value", pos);
        }

        char c = src.charAt(pos);
        switch (c) {
            case '{':
                return parseObjectInternal();
            case '[':
                return parseArrayInternal();
            case '"':
                return parseString();
            case 't':
            case 'f':
                return parseBoolean();
            case 'n':
                return parseNull();
            case '-':
            case '0':
            case '1':
            case '2':
            case '3':
            case '4':
            case '5':
            case '6':
            case '7':
            case '8':
            case '9':
                return parseNumber();
            default:
                throw new JsonParseException("Unexpected character '" + c + "' at position " + pos, pos);
        }
    }

    private Map<String, Object> parseObjectInternal() {
        expect('{');
        enterDepth();

        Map<String, Object> map = new LinkedHashMap<>();
        skipWhitespace();

        if (pos < len && src.charAt(pos) == '}') {
            pos++;
            exitDepth();
            return map;
        }

        while (true) {
            skipWhitespace();
            if (pos >= len) {
                throw new JsonParseException("Unterminated object: expected string key or '}'", pos);
            }

            if (src.charAt(pos) != '"') {
                throw new JsonParseException("Expected string key in object at position " + pos, pos);
            }

            String key = parseString();
            skipWhitespace();
            expect(':');

            Object value = parseValue();
            map.put(key, value);

            skipWhitespace();
            if (pos >= len) {
                throw new JsonParseException("Unterminated object: expected ',' or '}'", pos);
            }

            char next = src.charAt(pos);
            if (next == '}') {
                pos++;
                break;
            } else if (next == ',') {
                pos++;
            } else {
                throw new JsonParseException("Expected ',' or '}' in object, found '" + next + "' at position " + pos, pos);
            }
        }

        exitDepth();
        return map;
    }

    private List<Object> parseArrayInternal() {
        expect('[');
        enterDepth();

        List<Object> list = new ArrayList<>();
        skipWhitespace();

        if (pos < len && src.charAt(pos) == ']') {
            pos++;
            exitDepth();
            return list;
        }

        while (true) {
            Object value = parseValue();
            list.add(value);

            skipWhitespace();
            if (pos >= len) {
                throw new JsonParseException("Unterminated array: expected ',' or ']'", pos);
            }

            char next = src.charAt(pos);
            if (next == ']') {
                pos++;
                break;
            } else if (next == ',') {
                pos++;
            } else {
                throw new JsonParseException("Expected ',' or ']' in array, found '" + next + "' at position " + pos, pos);
            }
        }

        exitDepth();
        return list;
    }

    private String parseString() {
        expect('"');
        StringBuilder sb = new StringBuilder();

        while (pos < len) {
            char c = src.charAt(pos++);
            if (c == '"') {
                return sb.toString();
            }

            if (c == '\\') {
                if (pos >= len) {
                    throw new JsonParseException("Unfinished escape sequence at end of string", pos);
                }
                char esc = src.charAt(pos++);
                switch (esc) {
                    case '"':
                        sb.append('"');
                        break;
                    case '\\':
                        sb.append('\\');
                        break;
                    case '/':
                        sb.append('/');
                        break;
                    case 'b':
                        sb.append('\b');
                        break;
                    case 'f':
                        sb.append('\f');
                        break;
                    case 'n':
                        sb.append('\n');
                        break;
                    case 'r':
                        sb.append('\r');
                        break;
                    case 't':
                        sb.append('\t');
                        break;
                    case 'u':
                        if (pos + 4 > len) {
                            throw new JsonParseException("Incomplete unicode escape sequence \\u", pos);
                        }
                        String hex = src.substring(pos, pos + 4);
                        pos += 4;
                        try {
                            int code = Integer.parseInt(hex, 16);
                            sb.append((char) code);
                        } catch (NumberFormatException e) {
                            throw new JsonParseException("Invalid unicode escape \\u" + hex + " at position " + (pos - 4), pos - 4);
                        }
                        break;
                    default:
                        throw new JsonParseException("Invalid escape character '\\" + esc + "' at position " + (pos - 1), pos - 1);
                }
            } else {
                if (c < 0x20) {
                    throw new JsonParseException("Unescaped control character (0x" + Integer.toHexString(c) + ") at position " + (pos - 1), pos - 1);
                }
                sb.append(c);
            }
        }

        throw new JsonParseException("Unterminated string starting at position " + pos, pos);
    }

    private Number parseNumber() {
        int start = pos;
        if (src.charAt(pos) == '-') {
            pos++;
        }

        if (pos >= len) {
            throw new JsonParseException("Invalid number at position " + start, start);
        }

        char firstDigit = src.charAt(pos++);
        if (firstDigit < '0' || firstDigit > '9') {
            throw new JsonParseException("Invalid number at position " + start, start);
        }

        if (firstDigit == '0') {
            // Cannot have leading zeros like 0123
            if (pos < len && Character.isDigit(src.charAt(pos))) {
                throw new JsonParseException("Leading zero not allowed in number at position " + (pos - 1), pos - 1);
            }
        } else {
            while (pos < len && Character.isDigit(src.charAt(pos))) {
                pos++;
            }
        }

        boolean isFloating = false;

        // Decimal fraction
        if (pos < len && src.charAt(pos) == '.') {
            isFloating = true;
            pos++;
            if (pos >= len || !Character.isDigit(src.charAt(pos))) {
                throw new JsonParseException("Expected digit after decimal point at position " + pos, pos);
            }
            while (pos < len && Character.isDigit(src.charAt(pos))) {
                pos++;
            }
        }

        // Exponent
        if (pos < len && (src.charAt(pos) == 'e' || src.charAt(pos) == 'E')) {
            isFloating = true;
            pos++;
            if (pos < len && (src.charAt(pos) == '+' || src.charAt(pos) == '-')) {
                pos++;
            }
            if (pos >= len || !Character.isDigit(src.charAt(pos))) {
                throw new JsonParseException("Expected digit in exponent at position " + pos, pos);
            }
            while (pos < len && Character.isDigit(src.charAt(pos))) {
                pos++;
            }
        }

        String numStr = src.substring(start, pos);
        try {
            if (isFloating) {
                return Double.parseDouble(numStr);
            } else {
                return Long.parseLong(numStr);
            }
        } catch (NumberFormatException e) {
            throw new JsonParseException("Number out of range: '" + numStr + "' at position " + start, start);
        }
    }

    private Boolean parseBoolean() {
        if (src.startsWith("true", pos)) {
            pos += 4;
            return Boolean.TRUE;
        } else if (src.startsWith("false", pos)) {
            pos += 5;
            return Boolean.FALSE;
        }
        throw new JsonParseException("Invalid boolean token at position " + pos, pos);
    }

    private Object parseNull() {
        if (src.startsWith("null", pos)) {
            pos += 4;
            return null;
        }
        throw new JsonParseException("Invalid null token at position " + pos, pos);
    }

    private void skipWhitespace() {
        while (pos < len) {
            char c = src.charAt(pos);
            if (c == ' ' || c == '\t' || c == '\n' || c == '\r') {
                pos++;
            } else {
                break;
            }
        }
    }

    private void expect(char expected) {
        skipWhitespace();
        if (pos >= len || src.charAt(pos) != expected) {
            char actual = pos < len ? src.charAt(pos) : '\0';
            throw new JsonParseException("Expected '" + expected + "', but found '" + actual + "' at position " + pos, pos);
        }
        pos++;
    }

    private void enterDepth() {
        currentDepth++;
        if (currentDepth > MAX_NESTING_DEPTH) {
            throw new JsonParseException("JSON nesting depth exceeded maximum limit of " + MAX_NESTING_DEPTH, pos);
        }
    }

    private void exitDepth() {
        currentDepth--;
    }

    /**
     * Exception thrown when JSON parsing fails.
     */
    public static final class JsonParseException extends IllegalArgumentException {
        private final int position;

        public JsonParseException(String message, int position) {
            super(message + " (at position " + position + ")");
            this.position = position;
        }

        public int getPosition() {
            return position;
        }
    }
}
