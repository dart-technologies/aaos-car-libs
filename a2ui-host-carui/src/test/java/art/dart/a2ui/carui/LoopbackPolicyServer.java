/*
 * Copyright (C) 2026 Dart Technologies
 * Licensed under the Apache License, Version 2.0.
 */
package art.dart.a2ui.carui;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

final class LoopbackPolicyServer implements AutoCloseable {
    interface Connection {
        void serve(DataInputStream in, DataOutputStream out) throws Exception;
    }

    private final ServerSocket mServer;
    private final Thread mThread;
    private final AtomicReference<Throwable> mFailure = new AtomicReference<>();

    LoopbackPolicyServer(Connection handler) throws IOException {
        mServer = new ServerSocket(0, 8, InetAddress.getLoopbackAddress());
        mThread = new Thread(() -> {
            while (!mServer.isClosed()) {
                try (Socket socket = mServer.accept()) {
                    socket.setSoTimeout(2_000);
                    handler.serve(new DataInputStream(socket.getInputStream()),
                            new DataOutputStream(socket.getOutputStream()));
                } catch (IOException closed) {
                    if (mServer.isClosed()) return;
                    // The client intentionally closes on malformed frames and invalidation.
                } catch (Throwable failed) {
                    mFailure.set(failed);
                    return;
                }
            }
        }, "fake-policy-service");
        mThread.start();
    }

    PolicyServiceClient client() {
        return new PolicyServiceClient(mServer.getLocalPort());
    }

    static byte[] requestBytes(DataInputStream in) throws IOException {
        int length = in.readInt();
        byte[] body = new byte[length];
        in.readFully(body);
        return body;
    }

    static Map<?, ?> request(DataInputStream in) throws IOException {
        return new PolicyJson(new String(requestBytes(in), StandardCharsets.UTF_8)).read();
    }

    static void reply(DataOutputStream out, String json) throws IOException {
        byte[] body = (json + "\n").getBytes(StandardCharsets.UTF_8);
        out.writeInt(body.length);
        out.write(body);
        out.flush();
    }

    void stopAccepting() throws IOException {
        mServer.close();
    }

    @Override
    public void close() throws Exception {
        stopAccepting();
        mThread.join(3_000);
        if (mThread.isAlive()) throw new AssertionError("Fake policy server did not stop");
        if (mFailure.get() != null) throw new AssertionError(mFailure.get());
    }
}
