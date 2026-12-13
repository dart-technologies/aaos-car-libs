/* Copyright (C) 2026 Dart Technologies. Licensed under the Apache License, Version 2.0. */
package art.dart.a2ui.guest;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.io.Closeable;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

/**
 * Framed drive/admit client. One connection, sequential transactions; the
 * transport here is TCP (demo seam, 127.0.0.1 only) — production guests use
 * virtio/vsock with identical framing.
 */
public final class A2uiGuestClient implements Closeable {
    private final Socket mSocket;
    private final DataInputStream mInput;
    private final DataOutputStream mOutput;

    /** Connects over TCP. */
    public A2uiGuestClient(@NonNull String host, int port, int timeoutMs) throws IOException {
        mSocket = new Socket();
        mSocket.connect(new InetSocketAddress(host, port), timeoutMs);
        mSocket.setSoTimeout(timeoutMs);
        mInput = new DataInputStream(mSocket.getInputStream());
        mOutput = new DataOutputStream(mSocket.getOutputStream());
    }

    /**
     * Sends one request, returns the RAW reply bytes (needed for admission).
     * A framing error leaves the stream out of sync; close the client and reconnect.
     */
    @NonNull
    public byte[] transactRaw(@NonNull JSONObject request) throws IOException {
        mOutput.write(A2uiFrame.encode(request.toString().getBytes(StandardCharsets.UTF_8)));
        mOutput.flush();
        byte[] prefix = new byte[4];
        mInput.readFully(prefix);
        int length = A2uiFrame.decodeLength(prefix);
        if (length < 0 || length > A2uiFrame.REPLY_CAP) {
            throw new IOException("reply prefix " + Integer.toUnsignedString(length)
                    + " exceeds " + A2uiFrame.REPLY_CAP);
        }
        byte[] reply = new byte[length];
        if (reply.length > 0) {
            mInput.readFully(reply);
        }
        return reply;
    }

    /** Sends one request, returns the parsed reply. */
    @NonNull
    public JSONObject transact(@NonNull JSONObject request) throws IOException {
        try {
            return new JSONObject(new String(transactRaw(request), StandardCharsets.UTF_8));
        } catch (org.json.JSONException e) {
            throw new IOException("reply is not JSON", e);
        }
    }

    /** Sends one drive request. */
    @NonNull
    public JSONObject drive(@NonNull JSONObject request) throws IOException {
        return transact(request);
    }

    /** Asks the daemon to admit a (token, verbatim-bytes) pair. */
    @NonNull
    public JSONObject admit(@NonNull JSONObject token, @NonNull String projectionBytes)
            throws IOException {
        try {
            return transact(new JSONObject()
                    .put("op", "admit")
                    .put("token", token)
                    .put("projection", projectionBytes));
        } catch (org.json.JSONException e) {
            throw new IOException("cannot build admit request", e);
        }
    }

    @Override
    public void close() throws IOException {
        mSocket.close();
    }

    /**
     * Extracts the projection SUBSTRING from raw reply bytes verbatim (never
     * re-encode: any re-serialization fails as tampered). Null for a missing
     * or ambiguous projection, a non-container value, or a malformed reply.
     */
    @Nullable
    public static String extractProjection(@NonNull byte[] replyBytes) {
        try {
            String text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(replyBytes))
                    .toString();
            return new ProjectionReader(text).read();
        } catch (CharacterCodingException | JSONException e) {
            return null;
        }
    }

    private static final class ProjectionReader {
        private static final Pattern NUMBER =
                Pattern.compile("-?(?:0|[1-9][0-9]*)(?:\\.[0-9]+)?(?:[eE][+-]?[0-9]+)?");
        private final String mText;
        private final Matcher mNumber;
        private int mPosition;

        ProjectionReader(String text) {
            mText = text;
            mNumber = NUMBER.matcher(text);
        }

        @Nullable
        String read() throws JSONException {
            if (!take('{') || take('}')) {
                return null;
            }
            String projection = null;
            do {
                int nameStart = mPosition;
                readString();
                Object name = new JSONTokener(mText.substring(nameStart, mPosition)).nextValue();
                require(':');
                char value = peek();
                int valueStart = mPosition;
                skipValue();
                if ("projection".equals(name)) {
                    if (projection != null || (value != '{' && value != '[')) {
                        return null;
                    }
                    projection = mText.substring(valueStart, mPosition);
                }
            } while (take(','));
            require('}');
            peek();
            return mPosition == mText.length() ? projection : null;
        }

        private void skipValue() throws JSONException {
            ArrayDeque<Character> containers = new ArrayDeque<>();
            while (true) {
                char token = peek();
                if (token == '{' || token == '[') {
                    mPosition++;
                    char end = token == '{' ? '}' : ']';
                    if (!take(end)) {
                        containers.push(end);
                        if (end == '}') {
                            readString();
                            require(':');
                        }
                        continue;
                    }
                } else if (token == '"') {
                    readString();
                } else if (token == 't') {
                    requireLiteral("true");
                } else if (token == 'f') {
                    requireLiteral("false");
                } else if (token == 'n') {
                    requireLiteral("null");
                } else if (mNumber.region(mPosition, mText.length()).lookingAt()) {
                    mPosition = mNumber.end();
                } else {
                    throw new JSONException("Expected JSON value");
                }

                while (!containers.isEmpty() && take(containers.peek())) {
                    containers.pop();
                }
                if (containers.isEmpty()) {
                    return;
                }
                require(',');
                if (containers.peek() == '}') {
                    readString();
                    require(':');
                }
            }
        }

        private void readString() throws JSONException {
            require('"');
            while (mPosition < mText.length()) {
                char c = mText.charAt(mPosition++);
                if (c == '"') {
                    return;
                }
                if (c < ' ') {
                    break;
                }
                if (c == '\\') {
                    if (mPosition == mText.length()) {
                        break;
                    }
                    char escape = mText.charAt(mPosition++);
                    if (escape == 'u') {
                        for (int i = 0; i < 4; i++) {
                            if (mPosition == mText.length()
                                    || "0123456789abcdefABCDEF".indexOf(
                                            mText.charAt(mPosition++)) < 0) {
                                throw new JSONException("Invalid Unicode escape");
                            }
                        }
                    } else if ("\"\\/bfnrt".indexOf(escape) < 0) {
                        break;
                    }
                }
            }
            throw new JSONException("Invalid JSON string");
        }

        private void requireLiteral(String literal) throws JSONException {
            if (!mText.startsWith(literal, mPosition)) {
                throw new JSONException("Expected " + literal);
            }
            mPosition += literal.length();
        }

        private char peek() {
            while (mPosition < mText.length()) {
                char c = mText.charAt(mPosition);
                if (" \t\r\n".indexOf(c) < 0) {
                    return c;
                }
                mPosition++;
            }
            return 0;
        }

        private boolean take(char token) {
            if (peek() != token) {
                return false;
            }
            mPosition++;
            return true;
        }

        private void require(char token) throws JSONException {
            if (!take(token)) {
                throw new JSONException("Expected " + token);
            }
        }
    }
}
