/*
 * Copyright (C) 2026 Dart Technologies
 * Licensed under the Apache License, Version 2.0.
 */
package art.dart.a2ui.carui;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

final class PolicyJson {
    private static final Pattern NUMBER =
            Pattern.compile("-?(0|[1-9][0-9]*)(\\.[0-9]+)?([eE][+-]?[0-9]+)?");

    private final String mInput;
    private int mOffset;
    private int mNodes;
    private String mProjection;
    private String mToken;

    PolicyJson(String input) {
        mInput = input;
    }

    Map<?, ?> read() throws IOException {
        Object value = value(1);
        space();
        if (mOffset != mInput.length() || !(value instanceof Map)) throw malformed();
        return (Map<?, ?>) value;
    }

    String projection() {
        return mProjection;
    }

    String token() {
        return mToken;
    }

    private Object value(int depth) throws IOException {
        if (depth > 64 || ++mNodes > 8192) throw malformed();
        space();
        if (take('{')) {
            Map<String, Object> result = new LinkedHashMap<>();
            space();
            if (take('}')) return result;
            do {
                space();
                String key = string();
                space();
                expect(':');
                space();
                int start = mOffset;
                if (result.containsKey(key)) throw malformed();
                result.put(key, value(depth + 1));
                if (depth == 1 && "projection".equals(key)) {
                    mProjection = mInput.substring(start, mOffset);
                }
                if (depth == 1 && "token".equals(key)) {
                    mToken = mInput.substring(start, mOffset);
                }
                space();
            } while (take(','));
            expect('}');
            return result;
        }
        if (take('[')) {
            List<Object> result = new ArrayList<>();
            space();
            if (take(']')) return result;
            do {
                result.add(value(depth + 1));
                space();
            } while (take(','));
            expect(']');
            return result;
        }
        if (peek('"')) return string();
        if (literal("true")) return true;
        if (literal("false")) return false;
        if (literal("null")) return null;
        int start = mOffset;
        while (mOffset < mInput.length()
                && "-+0123456789.eE".indexOf(mInput.charAt(mOffset)) != -1) mOffset++;
        if (mOffset - start > 64) throw malformed();
        String number = mInput.substring(start, mOffset);
        if (!NUMBER.matcher(number).matches()) throw malformed();
        try {
            return new BigDecimal(number);
        } catch (NumberFormatException invalid) {
            throw malformed();
        }
    }

    private String string() throws IOException {
        expect('"');
        StringBuilder result = new StringBuilder();
        while (mOffset < mInput.length()) {
            char c = mInput.charAt(mOffset++);
            if (c == '"') {
                if (!StandardCharsets.UTF_8.newEncoder().canEncode(result)) {
                    throw malformed();
                }
                return result.toString();
            }
            if (c < 0x20) throw malformed();
            if (c == '\\') {
                if (mOffset == mInput.length()) throw malformed();
                c = mInput.charAt(mOffset++);
                switch (c) {
                    case '"': case '\\': case '/': break;
                    case 'b': c = '\b'; break;
                    case 'f': c = '\f'; break;
                    case 'n': c = '\n'; break;
                    case 'r': c = '\r'; break;
                    case 't': c = '\t'; break;
                    case 'u':
                        int code = 0;
                        for (int i = 0; i < 4; i++) {
                            if (mOffset == mInput.length()) throw malformed();
                            char hex = mInput.charAt(mOffset++);
                            int digit = "0123456789abcdef".indexOf(Character.toLowerCase(hex));
                            if (hex > 127 || digit < 0) throw malformed();
                            code = code * 16 + digit;
                        }
                        c = (char) code;
                        break;
                    default: throw malformed();
                }
            }
            result.append(c);
        }
        throw malformed();
    }

    private boolean literal(String text) {
        if (!mInput.startsWith(text, mOffset)) return false;
        mOffset += text.length();
        return true;
    }

    private void space() {
        while (mOffset < mInput.length()
                && " \r\n\t".indexOf(mInput.charAt(mOffset)) != -1) mOffset++;
    }

    private boolean peek(char c) {
        return mOffset < mInput.length() && mInput.charAt(mOffset) == c;
    }

    private boolean take(char c) {
        if (!peek(c)) return false;
        mOffset++;
        return true;
    }

    private void expect(char c) throws IOException {
        if (!take(c)) throw malformed();
    }

    private static IOException malformed() {
        return new IOException("Malformed policy JSON");
    }

    static String encode(Object value, int maxChars) throws IOException {
        StringBuilder out = new StringBuilder();
        write(out, value, maxChars, 1);
        return out.toString();
    }

    private static void write(StringBuilder out, Object value, int max, int depth)
            throws IOException {
        if (depth > 32 || out.length() >= max) throw malformed();
        if (value == null || value instanceof Boolean) {
            out.append(value);
        } else if (value instanceof Number) {
            String number = value.toString();
            if (number.length() > 64 || !NUMBER.matcher(number).matches()) throw malformed();
            out.append(number);
        } else if (value instanceof String) {
            out.append('"');
            String text = (String) value;
            for (int i = 0; i < text.length(); i++) {
                if (out.length() >= max) throw malformed();
                char c = text.charAt(i);
                if (c == '"' || c == '\\') out.append('\\').append(c);
                else if (c < 0x20) {
                    out.append("\\u00").append(Character.forDigit(c >> 4, 16))
                            .append(Character.forDigit(c & 15, 16));
                } else out.append(c);
            }
            out.append('"');
        } else if (value instanceof Map) {
            out.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
                if (!first) out.append(',');
                first = false;
                if (!(entry.getKey() instanceof String)) throw malformed();
                write(out, entry.getKey(), max, depth + 1);
                out.append(':');
                write(out, entry.getValue(), max, depth + 1);
            }
            out.append('}');
        } else if (value instanceof List) {
            out.append('[');
            boolean first = true;
            for (Object item : (List<?>) value) {
                if (!first) out.append(',');
                first = false;
                write(out, item, max, depth + 1);
            }
            out.append(']');
        } else {
            throw malformed();
        }
        if (out.length() > max) throw malformed();
    }
}
