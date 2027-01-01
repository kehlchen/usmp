package dev.kehlchen.ultimatesmp.it.harness;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Minimal read-only JSON parser, so the harness needs no third-party dependency. */
final class Json {
    private static final int MAX_DEPTH = 64;
    private final String text;
    private int position;

    private Json(String text) {
        this.text = text;
    }

    static Object parse(String text) {
        Json json = new Json(text);
        Object value = json.value(0);
        json.skipWhitespace();
        if (json.position != text.length()) {
            throw json.error("trailing data");
        }
        return value;
    }

    private Object value(int depth) {
        if (depth > MAX_DEPTH) {
            throw error("nesting too deep");
        }
        skipWhitespace();
        char c = peek();
        if (c == '{') {
            position++;
            Map<String, Object> map = new LinkedHashMap<>();
            while (!consume('}')) {
                skipWhitespace();
                String key = string();
                expect(':');
                map.put(key, value(depth + 1));
                if (!consume(',')) {
                    expect('}');
                    break;
                }
            }
            return map;
        }
        if (c == '[') {
            position++;
            List<Object> list = new ArrayList<>();
            while (!consume(']')) {
                list.add(value(depth + 1));
                if (!consume(',')) {
                    expect(']');
                    break;
                }
            }
            return list;
        }
        if (c == '"') {
            return string();
        }
        int start = position;
        while (position < text.length() && "+-.0123456789eEaflnrstu".indexOf(text.charAt(position)) >= 0) {
            position++;
        }
        String word = text.substring(start, position);
        return switch (word) {
            case "true" -> Boolean.TRUE;
            case "false" -> Boolean.FALSE;
            case "null" -> null;
            default -> {
                try {
                    yield Double.valueOf(word);
                } catch (NumberFormatException ex) {
                    throw error("unexpected token");
                }
            }
        };
    }

    private String string() {
        if (peek() != '"') {
            throw error("expected a string");
        }
        position++;
        StringBuilder out = new StringBuilder();
        while (true) {
            char c = next();
            if (c == '"') {
                return out.toString();
            }
            if (c != '\\') {
                out.append(c);
                continue;
            }
            char escaped = next();
            switch (escaped) {
                case 'n' -> out.append('\n');
                case 't' -> out.append('\t');
                case 'r' -> out.append('\r');
                case 'b' -> out.append('\b');
                case 'f' -> out.append('\f');
                case 'u' -> {
                    if (position + 4 > text.length()) {
                        throw error("truncated unicode escape");
                    }
                    out.append((char) Integer.parseInt(text.substring(position, position + 4), 16));
                    position += 4;
                }
                default -> out.append(escaped);
            }
        }
    }

    private void skipWhitespace() {
        while (position < text.length() && Character.isWhitespace(text.charAt(position))) {
            position++;
        }
    }

    private boolean consume(char expected) {
        skipWhitespace();
        if (peek() == expected) {
            position++;
            return true;
        }
        return false;
    }

    private void expect(char expected) {
        if (!consume(expected)) {
            throw error("expected '" + expected + "'");
        }
    }

    private char peek() {
        if (position >= text.length()) {
            throw error("unexpected end");
        }
        return text.charAt(position);
    }

    private char next() {
        char c = peek();
        position++;
        return c;
    }

    private IllegalArgumentException error(String reason) {
        return new IllegalArgumentException("Invalid JSON at offset " + position + ": " + reason);
    }
}
