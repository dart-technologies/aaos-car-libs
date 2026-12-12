/* Copyright (C) 2026 Dart Technologies. Licensed under the Apache License, Version 2.0. */
package art.dart.a2ui.guest;

import androidx.annotation.NonNull;
import java.io.Closeable;
import java.io.IOException;
import org.json.JSONObject;

/**
 * Display-path admission gate: render only daemon-admitted projections.
 *
 * <p>Disabled by default (pass-through): enforcement activates only when a
 * daemon endpoint is configured, so unenrolled builds behave exactly as
 * today. When enabled, every (token, verbatim-bytes) pair goes to the
 * daemon's {@code admit} verb; ALLOW renders, anything else withholds
 * (render nothing new, keep the last frame). UNREACHABLE fails closed:
 * a renderer that cannot reach the daemon must not render.
 *
 * <p>Wiring point (demo sprint): the host's render entry calls
 * {@link #admit} with the drive reply's token + verbatim projection
 * substring ({@link A2uiGuestClient#extractProjection}) and renders only
 * on {@link Verdict#ALLOW}. Tokens arrive on drive replies when the
 * daemon holds a registry; see a2ui-qnx docs/WIRE-SCHEMA.md.
 */
public final class AdmitGate implements Closeable {
    /** Admission outcome. Only ALLOW renders. */
    public enum Verdict {
        ALLOW,
        REFUSE,
        UNREACHABLE,
    }

    private final A2uiGuestClient mClient;
    private final boolean mEnabled;

    private AdmitGate(A2uiGuestClient client, boolean enabled) {
        mClient = client;
        mEnabled = enabled;
    }

    /** Pass-through gate: enforcement off, admits locally without I/O. */
    @NonNull
    public static AdmitGate disabled() {
        return new AdmitGate(null, false);
    }

    /** Live gate over the TCP demo seam (emulator via adb reverse). */
    @NonNull
    public static AdmitGate tcp(@NonNull String host, int port, int timeoutMs)
            throws IOException {
        return new AdmitGate(new A2uiGuestClient(host, port, timeoutMs), true);
    }

    public boolean isEnabled() {
        return mEnabled;
    }

    /** Admits a (token, verbatim-bytes) pair. Never throws. */
    @NonNull
    public Verdict admit(@NonNull JSONObject token, @NonNull String projectionBytes) {
        if (!mEnabled) {
            return Verdict.ALLOW;
        }
        try {
            JSONObject reply = mClient.admit(token, projectionBytes);
            return "allow".equals(reply.optString("admit")) ? Verdict.ALLOW : Verdict.REFUSE;
        } catch (IOException | RuntimeException e) {
            return Verdict.UNREACHABLE;
        }
    }

    @Override
    public void close() throws IOException {
        if (mClient != null) {
            mClient.close();
        }
    }
}
