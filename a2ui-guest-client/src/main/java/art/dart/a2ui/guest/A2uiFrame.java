/* Copyright (C) 2026 Dart Technologies. Licensed under the Apache License, Version 2.0. */
package art.dart.a2ui.guest;

import androidx.annotation.NonNull;

/** Length-prefix framing: u32 big-endian + bytes, caps shared with the daemon. */
public final class A2uiFrame {
    /** Maximum payload in a request sent to the daemon. */
    public static final int FRAME_CAP = 64 * 1024;

    /** Maximum payload in a reply received from the daemon. */
    public static final int REPLY_CAP = 256 * 1024;

    private A2uiFrame() {
    }

    /** Encodes one frame. Throws IllegalArgumentException over the cap. */
    @NonNull
    public static byte[] encode(@NonNull byte[] payload) {
        if (payload.length > FRAME_CAP) {
            throw new IllegalArgumentException("payload " + payload.length + " exceeds " + FRAME_CAP);
        }
        byte[] out = new byte[4 + payload.length];
        out[0] = (byte) (payload.length >>> 24);
        out[1] = (byte) (payload.length >>> 16);
        out[2] = (byte) (payload.length >>> 8);
        out[3] = (byte) payload.length;
        System.arraycopy(payload, 0, out, 4, payload.length);
        return out;
    }

    /** Decodes a 4-byte big-endian length prefix. */
    public static int decodeLength(@NonNull byte[] prefix) {
        if (prefix.length != 4) {
            throw new IllegalArgumentException("prefix must be 4 bytes");
        }
        return ((prefix[0] & 0xff) << 24)
                | ((prefix[1] & 0xff) << 16)
                | ((prefix[2] & 0xff) << 8)
                | (prefix[3] & 0xff);
    }
}
