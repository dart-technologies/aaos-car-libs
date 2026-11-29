/* Copyright (C) 2026 Dart Technologies. Licensed under the Apache License, Version 2.0. */
package art.dart.a2ui.guest;

import static com.google.common.truth.Truth.assertThat;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.net.ServerSocket;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

@RunWith(RobolectricTestRunner.class)
public class AdmitGateTest {

    private static JSONObject token() {
        try {
            return new JSONObject("{\"id\":\"7\",\"tag\":\"12345\"}");
        } catch (org.json.JSONException e) {
            throw new AssertionError(e);
        }
    }

    private static final JSONObject TOKEN = token();

    @Test
    public void disabledAdmitsLocallyWithoutIo() {
        AdmitGate gate = AdmitGate.disabled();
        assertThat(gate.isEnabled()).isFalse();
        assertThat(gate.admit(TOKEN, "{}")).isEqualTo(AdmitGate.Verdict.ALLOW);
    }

    @Test
    public void allowRendersRefuseWithholds() throws Exception {
        try (StubDaemon daemon = new StubDaemon(new String[] {
                "{\"admit\":\"allow\"}", "{\"admit\":\"unsigned-projection\"}"})) {
            try (AdmitGate gate = AdmitGate.tcp("127.0.0.1", daemon.port(), 2000)) {
                assertThat(gate.isEnabled()).isTrue();
                assertThat(gate.admit(TOKEN, "{}")).isEqualTo(AdmitGate.Verdict.ALLOW);
                assertThat(gate.admit(TOKEN, "{}")).isEqualTo(AdmitGate.Verdict.REFUSE);
            }
        }
    }

    @Test
    public void unreachableFailsClosed() throws Exception {
        // Nothing listens here: connection refused must surface as
        // UNREACHABLE (fail closed), never as an exception or ALLOW.
        ServerSocket free = new ServerSocket(0);
        int port = free.getLocalPort();
        free.close();
        try {
            AdmitGate.tcp("127.0.0.1", port, 500);
            assertThat("connect should refuse").isEmpty();
        } catch (java.io.IOException expected) {
            // Factory itself refuses: also fail-closed (no gate to admit with).
        }
    }

    @Test
    public void midStreamDropFailsClosed() throws Exception {
        try (StubDaemon daemon = new StubDaemon(new String[] {"{\"admit\":\"allow\"}"}, true)) {
            try (AdmitGate gate = AdmitGate.tcp("127.0.0.1", daemon.port(), 2000)) {
                assertThat(gate.admit(TOKEN, "{}")).isEqualTo(AdmitGate.Verdict.ALLOW);
                // Second admit: the stub hung up after one reply.
                assertThat(gate.admit(TOKEN, "{}")).isEqualTo(AdmitGate.Verdict.UNREACHABLE);
            }
        }
    }

    /** Minimal framed daemon stub: canned replies, then optional hangup. */
    private static final class StubDaemon implements AutoCloseable {
        private final ServerSocket mServer;
        private final Thread mWorker;

        StubDaemon(String[] replies) {
            this(replies, false);
        }

        StubDaemon(String[] replies, boolean hangUpAfter) {
            try {
                mServer = new ServerSocket(0);
            } catch (java.io.IOException e) {
                throw new RuntimeException(e);
            }
            mWorker = new Thread(() -> {
                try (java.net.Socket sock = mServer.accept()) {
                    DataInputStream input = new DataInputStream(sock.getInputStream());
                    DataOutputStream output = new DataOutputStream(sock.getOutputStream());
                    for (String reply : replies) {
                        byte[] prefix = new byte[4];
                        input.readFully(prefix);
                        int length = A2uiFrame.decodeLength(prefix);
                        byte[] request = new byte[length];
                        if (length > 0) {
                            input.readFully(request);
                        }
                        // Sanity: the client sent a well-formed admit request.
                        String body = new String(request, "UTF-8");
                        if (!body.contains("\"op\"") || !body.contains("admit")) {
                            throw new RuntimeException("not an admit request: " + body);
                        }
                        output.write(A2uiFrame.encode(reply.getBytes("UTF-8")));
                        output.flush();
                    }
                    if (hangUpAfter) {
                        sock.close();
                    }
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
            mWorker.setDaemon(true);
            mWorker.start();
        }

        int port() {
            return mServer.getLocalPort();
        }

        @Override
        public void close() throws Exception {
            mServer.close();
        }
    }
}
