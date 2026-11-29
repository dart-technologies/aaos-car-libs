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
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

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

    /** Sends one request, returns the RAW reply bytes (needed for admission). */
    @NonNull
    public byte[] transactRaw(@NonNull JSONObject request) throws IOException {
        mOutput.write(A2uiFrame.encode(request.toString().getBytes(StandardCharsets.UTF_8)));
        mOutput.flush();
        byte[] prefix = new byte[4];
        mInput.readFully(prefix);
        byte[] reply = new byte[A2uiFrame.decodeLength(prefix)];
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
     * re-encode: any re-serialization fails as tampered). Null when absent.
     */
    @Nullable
    public static String extractProjection(@NonNull byte[] replyBytes) {
        String text = new String(replyBytes, StandardCharsets.UTF_8);
        String key = "\"projection\":";
        int start = text.indexOf(key);
        if (start < 0) {
            return null;
        }
        start += key.length();
        while (start < text.length() && text.charAt(start) == ' ') {
            start++;
        }
        if (start >= text.length() || (text.charAt(start) != '{' && text.charAt(start) != '[')) {
            return null;
        }
        int depth = 0;
        boolean inString = false;
        boolean escaped = false;
        for (int i = start; i < text.length(); i++) {
            char c = text.charAt(i);
            if (inString) {
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
            } else if (c == '"') {
                inString = true;
            } else if (c == '{' || c == '[') {
                depth++;
            } else if (c == '}' || c == ']') {
                if (--depth == 0) {
                    return text.substring(start, i + 1);
                }
            }
        }
        return null;
    }
}
