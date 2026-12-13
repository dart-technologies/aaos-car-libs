/*
 * Copyright (C) 2026 Dart Technologies
 * Licensed under the Apache License, Version 2.0.
 */
package art.dart.a2ui.carui;

import android.net.LocalSocket;
import android.net.LocalSocketAddress;

import art.dart.a2ui.model.A2uiComponent;
import art.dart.a2ui.model.ComponentType;
import art.dart.a2ui.policy.A2uiActionClass;
import art.dart.a2ui.policy.A2uiActionPolicy.Decision;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketTimeoutException;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

final class PolicyServiceClient {
    static final int DEFAULT_PORT = 8788;
    static final String LAB_SOCKET = "a2ui-policy";
    static final int MAX_REQUEST_BYTES = 64 * 1024;
    static final int MAX_REPLY_BYTES = 256 * 1024;
    private static final int MAX_PROJECTION_BYTES = 4096;
    private static final long RPC_NANOS = TimeUnit.MILLISECONDS.toNanos(250);
    private static final String DISPLAY = "driver";
    private static final BigDecimal TOKEN_VERSION = BigDecimal.valueOf(2);

    private final InetSocketAddress mAddress;
    private final Supplier<LocalSocket> mLocalSocket;

    PolicyServiceClient(int port) {
        mAddress = new InetSocketAddress(InetAddress.getLoopbackAddress(), port);
        mLocalSocket = null;
    }

    private PolicyServiceClient(Supplier<LocalSocket> localSocket) {
        mAddress = null;
        mLocalSocket = localSocket;
    }

    static PolicyServiceClient forHost(boolean debuggable, boolean labRequested) {
        return debuggable && labRequested ? forLab(LocalSocket::new)
                : new PolicyServiceClient(DEFAULT_PORT);
    }

    static PolicyServiceClient forLab(Supplier<LocalSocket> localSocket) {
        return new PolicyServiceClient(localSocket);
    }

    static final class Proposal {
        private final Map<?, ?> mRequest;

        Proposal(String json) throws IOException {
            if (json.length() > MAX_REQUEST_BYTES) throw protocolError();
            mRequest = new PolicyJson(json).read();
            if (mRequest.size() != 8 || !mRequest.keySet().containsAll(Arrays.asList(
                    "op", "surfaceId", "version", "catalogId", "display", "root", "components",
                    "dataModel"))
                    || !"drive".equals(mRequest.get("op")) || !DISPLAY.equals(mRequest.get("display"))
                    || !(mRequest.get("components") instanceof List)
                    || !(mRequest.get("dataModel") instanceof Map)) {
                throw protocolError();
            }
        }

        boolean isForSurface(String id) {
            return id.equals(mRequest.get("surfaceId"));
        }
    }

    static final class Admission {
        final A2uiComponent mTree;
        final String mProjection;
        final Map<String, Decision> mDecisions;
        final Reading mReading;

        Admission(A2uiComponent tree, String projection, Map<String, Decision> decisions,
                Reading reading) {
            mTree = tree;
            mProjection = projection;
            mDecisions = decisions;
            mReading = reading;
        }

        boolean sameContent(Admission other) {
            return mProjection.equals(other.mProjection) && mDecisions.equals(other.mDecisions)
                    && mReading.equals(other.mReading);
        }
    }

    record Reading(int mask, boolean trustworthy, String source) {}

    record Verdict(Decision decision, Reading reading) {}

    Admission admit(Proposal proposal) throws IOException {
        ByteBuffer frame = frame(proposal.mRequest);
        try (Connection connection = open()) {
            long deadline = System.nanoTime() + RPC_NANOS;
            PolicyJson drive = connection.exchange(frame, deadline);
            Map<?, ?> reply = drive.read();
            Reading reading = reading(reply);
            if (!TOKEN_VERSION.equals(object(reply.get("token")).get("v"))) {
                throw protocolError();
            }
            String token = drive.token();
            if (token.length() > MAX_REQUEST_BYTES) throw protocolError();
            String projection = drive.projection();
            if (projection == null || projection.length() > MAX_PROJECTION_BYTES
                    || projection.getBytes(StandardCharsets.UTF_8).length > MAX_PROJECTION_BYTES) {
                throw protocolError();
            }
            Map<String, Decision> decisions = new HashMap<>();
            for (Map.Entry<?, ?> entry : object(reply.get("decisions")).entrySet()) {
                decisions.put((String) entry.getKey(), decision(entry.getValue()));
            }
            for (Object value : object(reply.get("classes")).values()) {
                actionClass(value);
            }
            if (!(reply.get("removed") instanceof List)) throw protocolError();
            Object tree = reply.get("projection");
            if (tree != null) object(tree);
            remaining(deadline);

            deadline = System.nanoTime() + RPC_NANOS;
            Map<?, ?> admit = connection.exchange(frame("{\"op\":\"admit\",\"token\":" + token
                    + ",\"projection\":" + PolicyJson.encode(projection, MAX_REQUEST_BYTES)
                    + "}"), deadline).read();
            if (admit.size() != 1 || !"allow".equals(admit.get("admit"))) {
                throw protocolError();
            }
            A2uiComponent decoded = tree == null ? null : component(object(tree), new HashSet<>());
            remaining(deadline);
            return new Admission(decoded, projection, Collections.unmodifiableMap(decisions),
                    reading);
        }
    }

    Verdict invoke(String action) throws IOException {
        ByteBuffer frame = frame(fields("op", "invoke", "display", DISPLAY, "action", action));
        try (Connection connection = open()) {
            long deadline = System.nanoTime() + RPC_NANOS;
            Map<?, ?> reply = connection.exchange(frame, deadline).read();
            Reading reading = reading(reply);
            if (!action.equals(reply.get("action"))) throw protocolError();
            actionClass(reply.get("class"));
            Decision decision = decision(reply.get("decision"));
            remaining(deadline);
            return new Verdict(decision, reading);
        }
    }

    private interface Connection extends java.io.Closeable {
        PolicyJson exchange(ByteBuffer frame, long deadline) throws IOException;
    }

    private Connection open() throws IOException {
        if (mLocalSocket != null) return new LocalConnection(mLocalSocket.get());
        return new TcpConnection(mAddress);
    }

    private static final class TcpConnection implements Connection {
        private final InetSocketAddress mAddress;
        private final SocketChannel mChannel;
        private final Selector mSelector;
        private SelectionKey mKey;

        TcpConnection(InetSocketAddress address) throws IOException {
            mAddress = address;
            mChannel = SocketChannel.open();
            try {
                mSelector = Selector.open();
            } catch (IOException error) {
                mChannel.close();
                throw error;
            }
        }

        @Override
        public PolicyJson exchange(ByteBuffer frame, long deadline) throws IOException {
            if (mKey == null) mKey = connect(mChannel, mSelector, mAddress, deadline);
            return exchangeTcp(mKey, frame, deadline);
        }

        @Override
        public void close() throws IOException {
            try {
                mSelector.close();
            } finally {
                mChannel.close();
            }
        }
    }

    private static final class LocalConnection implements Connection {
        private static final LocalSocketAddress ADDRESS =
                new LocalSocketAddress(LAB_SOCKET, LocalSocketAddress.Namespace.ABSTRACT);
        private static final ScheduledThreadPoolExecutor DEADLINES =
                new ScheduledThreadPoolExecutor(1, task -> {
                    Thread thread = new Thread(task, "policy-local-deadline");
                    thread.setDaemon(true);
                    return thread;
                });
        static {
            DEADLINES.setRemoveOnCancelPolicy(true);
        }

        private final LocalSocket mSocket;
        private boolean mConnected;

        LocalConnection(LocalSocket socket) {
            mSocket = socket;
        }

        @Override
        public PolicyJson exchange(ByteBuffer frame, long deadline) throws IOException {
            var timeout = DEADLINES.schedule(() -> {
                try {
                    close();
                } catch (IOException ignored) {
                    // The RPC still rejects any result received after its deadline.
                }
            }, remaining(deadline), TimeUnit.NANOSECONDS);
            try {
                if (!mConnected) {
                    mSocket.connect(ADDRESS);
                    mConnected = true;
                }
                mSocket.setSoTimeout((int) (1 + TimeUnit.NANOSECONDS.toMillis(remaining(deadline))));
                mSocket.getOutputStream().write(frame.array(), frame.position(), frame.remaining());
                InputStream input = mSocket.getInputStream();
                byte[] prefix = new byte[Integer.BYTES];
                readLocal(input, prefix, deadline);
                byte[] body = new byte[replyLength(ByteBuffer.wrap(prefix))];
                readLocal(input, body, deadline);
                return decodeReply(ByteBuffer.wrap(body), deadline);
            } finally {
                timeout.cancel(false);
            }
        }

        private static void readLocal(InputStream input, byte[] buffer, long deadline)
                throws IOException {
            int offset = 0;
            while (offset < buffer.length) {
                remaining(deadline);
                int count = input.read(buffer, offset, buffer.length - offset);
                if (count < 0) throw new EOFException("Truncated policy frame");
                offset += count;
            }
        }

        @Override
        public void close() throws IOException {
            mSocket.close();
        }
    }

    private static SelectionKey connect(SocketChannel channel, Selector selector,
            InetSocketAddress address, long deadline)
            throws IOException {
        channel.configureBlocking(false);
        SelectionKey key = channel.register(selector, 0);
        if (!channel.connect(address)) {
            do {
                await(key, SelectionKey.OP_CONNECT, deadline);
            } while (!channel.finishConnect());
        }
        return key;
    }

    private static PolicyJson exchangeTcp(SelectionKey key, ByteBuffer frame, long deadline)
            throws IOException {
        SocketChannel channel = (SocketChannel) key.channel();
        while (frame.hasRemaining()) {
            remaining(deadline);
            if (channel.write(frame) == 0) await(key, SelectionKey.OP_WRITE, deadline);
        }
        ByteBuffer prefix = ByteBuffer.allocate(4);
        read(key, prefix, deadline);
        prefix.flip();
        ByteBuffer body = ByteBuffer.allocate(replyLength(prefix));
        read(key, body, deadline);
        body.flip();
        return decodeReply(body, deadline);
    }

    private static int replyLength(ByteBuffer prefix) throws IOException {
        int length = prefix.getInt();
        if (length <= 0 || length > MAX_REPLY_BYTES) throw protocolError();
        return length;
    }

    private static PolicyJson decodeReply(ByteBuffer body, long deadline) throws IOException {
        remaining(deadline);
        return new PolicyJson(StandardCharsets.UTF_8.newDecoder().decode(body).toString());
    }

    private static void read(SelectionKey key, ByteBuffer buffer, long deadline) throws IOException {
        SocketChannel channel = (SocketChannel) key.channel();
        while (buffer.hasRemaining()) {
            remaining(deadline);
            int count = channel.read(buffer);
            if (count < 0) throw new EOFException("Truncated policy frame");
            if (count == 0) await(key, SelectionKey.OP_READ, deadline);
        }
    }

    private static ByteBuffer frame(Map<?, ?> request) throws IOException {
        return frame(PolicyJson.encode(request, MAX_REQUEST_BYTES));
    }

    private static ByteBuffer frame(String json) throws IOException {
        if (json.length() > MAX_REQUEST_BYTES) throw protocolError();
        ByteBuffer body = StandardCharsets.UTF_8.newEncoder().encode(CharBuffer.wrap(json));
        if (body.remaining() > MAX_REQUEST_BYTES) throw protocolError();
        ByteBuffer frame = ByteBuffer.allocate(4 + body.remaining());
        frame.putInt(body.remaining()).put(body);
        frame.flip();
        return frame;
    }

    private static void await(SelectionKey key, int operation, long deadline) throws IOException {
        key.interestOps(operation);
        Selector selector = key.selector();
        selector.select(1 + TimeUnit.NANOSECONDS.toMillis(remaining(deadline)));
        selector.selectedKeys().clear();
    }

    private static long remaining(long deadline) throws IOException {
        long nanos = deadline - System.nanoTime();
        if (nanos <= 0 || Thread.currentThread().isInterrupted()) {
            throw new SocketTimeoutException("Policy RPC deadline elapsed");
        }
        return nanos;
    }

    private static Reading reading(Map<?, ?> reply) throws IOException {
        if (reply.containsKey("error") || !DISPLAY.equals(reply.get("display"))
                || !(reply.get("mask") instanceof BigDecimal)
                || !(reply.get("trustworthy") instanceof Boolean)) {
            throw protocolError();
        }
        BigDecimal mask = (BigDecimal) reply.get("mask");
        if (mask.scale() != 0 || mask.signum() < 0
                || mask.compareTo(BigDecimal.valueOf(Integer.MAX_VALUE)) > 0) throw protocolError();
        String source = string(reply, "source");
        if (!Arrays.asList("delivered", "never-delivered", "disconnected", "demo").contains(source)
                || (Boolean.TRUE.equals(reply.get("trustworthy")) && !"delivered".equals(source))) {
            throw protocolError();
        }
        return new Reading(mask.intValue(), (Boolean) reply.get("trustworthy"), source);
    }

    private static Map<String, Object> fields(Object... pairs) {
        Map<String, Object> fields = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            fields.put((String) pairs[i], pairs[i + 1]);
        }
        return fields;
    }

    private static A2uiComponent component(Map<?, ?> node, Set<String> ids) throws IOException {
        String id = string(node, "id");
        ComponentType type = ComponentType.fromCatalogName(string(node, "type"));
        if (type == null || !ids.add(id) || !(node.get("children") instanceof List)) {
            throw protocolError();
        }
        A2uiComponent.Builder builder = new A2uiComponent.Builder(type).setId(id)
                .setTitle(optionalString(node, "title")).setSubtitle(optionalString(node, "subtitle"))
                .setAction(optionalString(node, "action"))
                .setVoicePhrase(optionalString(node, "voicePhrase"));
        if (node.containsKey("actionClass")) {
            builder.setActionClass(actionClass(node.get("actionClass")));
        }
        for (Object child : (List<?>) node.get("children")) {
            builder.addChild(component(object(child), ids));
        }
        return builder.build();
    }

    private static Map<?, ?> object(Object value) throws IOException {
        if (!(value instanceof Map)) throw protocolError();
        return (Map<?, ?>) value;
    }

    private static String optionalString(Map<?, ?> object, String key) throws IOException {
        return object.containsKey(key) ? string(object, key) : null;
    }

    private static String string(Map<?, ?> object, String key) throws IOException {
        Object value = object.get(key);
        if (!(value instanceof String)) throw protocolError();
        return (String) value;
    }

    private static Decision decision(Object value) throws IOException {
        if (!(value instanceof String)) throw protocolError();
        try {
            return Decision.valueOf((String) value);
        } catch (IllegalArgumentException invalid) {
            throw protocolError();
        }
    }

    private static A2uiActionClass actionClass(Object value) throws IOException {
        if (!(value instanceof String)) throw protocolError();
        try {
            return A2uiActionClass.valueOf((String) value);
        } catch (IllegalArgumentException invalid) {
            throw protocolError();
        }
    }

    private static IOException protocolError() {
        return new IOException("Invalid or refused policy service response");
    }
}
