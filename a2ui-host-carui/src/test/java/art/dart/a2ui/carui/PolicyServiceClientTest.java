/*
 * Copyright (C) 2026 Dart Technologies
 * Licensed under the Apache License, Version 2.0.
 */
package art.dart.a2ui.carui;

import static art.dart.a2ui.carui.LoopbackPolicyServer.reply;
import static art.dart.a2ui.carui.LoopbackPolicyServer.request;
import static com.google.common.truth.Truth.assertThat;
import static org.junit.Assert.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.net.LocalSocket;
import android.net.LocalSocketAddress;

import art.dart.a2ui.policy.A2uiActionPolicy.Decision;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class PolicyServiceClientTest {
    private static final String V2_TAG =
            "a8bd5ad2b4151514c86289cb48bfa4910c7c51093061569a10aa42086fa43da0";
    static final String V2_TOKEN = "{\"v\":2,\"id\":\"1\",\"tag\":\"" + V2_TAG + "\"}";
    static final String PROPOSAL = """
            {"op":"drive","surfaceId":"winter","version":"1.0","catalogId":"automotive",
             "display":"driver","root":"root","components":[{"id":"root","component":"Text",
             "title":"Hiver ❄"}],"dataModel":{}}
            """;
    private static final String PROJECTION = """
            { "title":"Hiver ❄ \\"x}\\" \\\\ \\u2603", "id":"root",
              "type":"Text", "children":[] }
            """.stripTrailing();

    static String drive(int mask, String projection, String decisions) {
        return "{\"display\":\"driver\",\"mask\":" + mask + ",\"trustworthy\":true,"
                + "\"source\":\"delivered\",\"projection\":" + projection
                + ",\"decisions\":" + decisions + ",\"classes\":{},\"removed\":[],"
                + "\"token\":" + V2_TOKEN + "}";
    }

    @Test
    public void fragmentedUtf8FramesAndExactTopLevelProjection() throws Exception {
        try (LoopbackPolicyServer server = new LoopbackPolicyServer((in, out) -> {
            byte[] bytes = LoopbackPolicyServer.requestBytes(in);
            String json = new String(bytes, StandardCharsets.UTF_8);
            assertThat(bytes.length).isGreaterThan(json.length());
            Map<?, ?> proposal = new PolicyJson(json).read();
            assertThat(proposal.get("op")).isEqualTo("drive");
            assertThat(proposal.containsKey("snapshot")).isFalse();
            assertThat(json).contains("Hiver ❄");
            String response = drive(0, PROJECTION, "{}").replace("\"mask\":0",
                    "\"extra\":{\"projection\":null},\"mask\":0")
                    .replace("\"projection\":" + PROJECTION, "\"proje\\u0063tion\":" + PROJECTION);
            ByteArrayOutputStream bytesOut = new ByteArrayOutputStream();
            reply(new DataOutputStream(bytesOut), response);
            for (byte next : bytesOut.toByteArray()) {
                out.write(next);
                out.flush();
            }
            Map<?, ?> admit = request(in);
            assertThat(admit.get("projection")).isEqualTo(PROJECTION);
            assertThat(admit.get("token"))
                    .isEqualTo(Map.of("v", BigDecimal.valueOf(2), "id", "1", "tag", V2_TAG));
            reply(out, "{\"admit\":\"allow\"}");
        })) {
            assertThat(server.client().admit(new PolicyServiceClient.Proposal(PROPOSAL))
                    .mTree.getTitle()).isEqualTo("Hiver ❄ \"x}\" \\ ☃");
        }
    }

    @Test
    public void labSocketUsesAbstractEndpointAndSharesAdmissionFraming() throws Exception {
        LocalSocket socket = mock(LocalSocket.class);
        ByteArrayOutputStream sent = new ByteArrayOutputStream();
        ByteArrayOutputStream replies = new ByteArrayOutputStream();
        String token = "{ \"tag\":\"" + V2_TAG + "\", \"v\":2, \"id\":\"1\" }";
        DataOutputStream wire = new DataOutputStream(replies);
        reply(wire, drive(0, PROJECTION, "{}").replace(
                V2_TOKEN, token));
        reply(wire, "{\"admit\":\"allow\"}");
        when(socket.getInputStream()).thenReturn(new ByteArrayInputStream(replies.toByteArray()));
        when(socket.getOutputStream()).thenReturn(sent);
        PolicyServiceClient client = PolicyServiceClient.forLab(() -> socket);
        assertThat(client.admit(new PolicyServiceClient.Proposal(PROPOSAL)).mProjection)
                .isEqualTo(PROJECTION);
        verify(socket).connect(any(LocalSocketAddress.class));
        DataInputStream requests = new DataInputStream(new ByteArrayInputStream(sent.toByteArray()));
        assertThat(request(requests).get("op")).isEqualTo("drive");
        PolicyJson admit = new PolicyJson(new String(
                LoopbackPolicyServer.requestBytes(requests), StandardCharsets.UTF_8));
        assertThat(admit.read().get("projection")).isEqualTo(PROJECTION);
        assertThat(admit.token()).isEqualTo(token);
        verify(socket).close();
    }

    @Test
    public void labSocketClosesOnConnectFailureAndBadFrames() throws Exception {
        LocalSocket unavailable = mock(LocalSocket.class);
        doThrow(new IOException("unavailable")).when(unavailable).connect(any());
        assertThrows(IOException.class, () -> PolicyServiceClient.forLab(() -> unavailable)
                .admit(new PolicyServiceClient.Proposal(PROPOSAL)));
        verify(unavailable).close();

        for (int length : new int[]{1, 8, PolicyServiceClient.MAX_REPLY_BYTES + 1}) {
            LocalSocket socket = mock(LocalSocket.class);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            new DataOutputStream(bytes).writeInt(length);
            if (length == 1) bytes.write('{');
            when(socket.getInputStream()).thenReturn(new ByteArrayInputStream(bytes.toByteArray()));
            when(socket.getOutputStream()).thenReturn(new ByteArrayOutputStream());
            assertThrows(IOException.class, () -> PolicyServiceClient.forLab(() -> socket)
                    .invoke("applyWinterSetup"));
            verify(socket).close();
        }
    }

    @Test
    public void forwardsOpaqueTokenBytesUnchanged() throws Exception {
        for (String tag : new String[]{"0123456789abcdef0123456789abcdef",
                "ASNFZ4mrze8BI0VniavN7w=="}) {
            String token = "{ \"\\u0076\" : 2, \"tag\" : \"" + tag
                    + "\", \"extension\" : [null, 1e+02] }";
            try (LoopbackPolicyServer server = new LoopbackPolicyServer((in, out) -> {
                request(in);
                reply(out, drive(0, PROJECTION, "{}").replace(
                        V2_TOKEN, token));
                PolicyJson admit = new PolicyJson(new String(
                        LoopbackPolicyServer.requestBytes(in), StandardCharsets.UTF_8));
                Map<?, ?> wire = admit.read();
                assertThat(wire.get("op")).isEqualTo("admit");
                assertThat(wire.get("projection")).isEqualTo(PROJECTION);
                assertThat(admit.token()).isEqualTo(token);
                reply(out, "{\"admit\":\"allow\"}");
            })) {
                assertThat(server.client().admit(new PolicyServiceClient.Proposal(PROPOSAL))
                        .mTree.getTitle()).isEqualTo("Hiver ❄ \"x}\" \\ ☃");
            }
        }
    }

    @Test
    public void oversizedTokenDoesNotSendAnAdmitRequest() throws Exception {
        try (LoopbackPolicyServer server = new LoopbackPolicyServer((in, out) -> {
            request(in);
            reply(out, drive(0, PROJECTION, "{}").replace("\"" + V2_TAG + "\"",
                    "\"" + "é".repeat(PolicyServiceClient.MAX_REQUEST_BYTES / 2) + "\""));
            assertThat(in.read()).isEqualTo(-1);
        })) {
            assertThrows(IOException.class, () -> server.client().admit(
                    new PolicyServiceClient.Proposal(PROPOSAL)));
        }
    }

    @Test
    public void requestCapUsesBytesAndReplyCapRejectsUnsignedOverflow() throws Exception {
        AtomicInteger requests = new AtomicInteger();
        try (LoopbackPolicyServer server = new LoopbackPolicyServer((in, out) -> {
            requests.incrementAndGet();
            request(in);
            out.writeInt(-1);
        })) {
            assertThrows(IOException.class, () -> server.client().admit(
                    new PolicyServiceClient.Proposal(PROPOSAL.replace("Hiver ❄",
                            "❄".repeat(24_000)))));
            assertThat(requests.get()).isEqualTo(0);
            assertThrows(IOException.class, () -> server.client().admit(
                    new PolicyServiceClient.Proposal(PROPOSAL)));
            assertThat(requests.get()).isEqualTo(1);
        }
    }

    @Test
    public void rejectsTruncationMalformedJsonWrongDisplayAndNonAllowAdmissions() throws Exception {
        for (String drive : new String[]{null, "{\"projection\":null,\"projection\":null}",
                drive(0, PROJECTION, "{}").replace("\"driver\"", "\"passenger\""),
                drive(0, PROJECTION, "{}").replace(
                        V2_TOKEN, "null"),
                drive(0, PROJECTION, "{}").replace(
                        V2_TOKEN, "[]"),
                drive(0, PROJECTION, "{}").replace(PROJECTION, "\"" + "x".repeat(4097) + "\"")}) {
            try (LoopbackPolicyServer server = new LoopbackPolicyServer((in, out) -> {
                request(in);
                if (drive == null) {
                    out.writeInt(8);
                    out.writeByte('{');
                } else {
                    reply(out, drive);
                }
                assertThat(in.read()).isEqualTo(-1);
            })) {
                assertThrows(IOException.class, () -> server.client().admit(
                        new PolicyServiceClient.Proposal(PROPOSAL)));
            }
        }
        for (String verdict : new String[]{"{}", "{\"admit\":\"superseded-state\"}",
                "{\"admit\":\"unsigned-projection\"}", "{\"error\":{\"category\":\"malformed\"}}",
                "{\"admit\":\"expired\"}", "{\"admit\":\"unknown-reason\"}",
                "{\"admit\":\"projection-tampered\"}", "{\"admit\":true}",
                "{\"admit\":\"allow\"} {}", "{\"admit\":\"allow\",\"error\":{}}"}) {
            try (LoopbackPolicyServer server = new LoopbackPolicyServer((in, out) -> {
                request(in);
                reply(out, drive(0, PROJECTION, "{}"));
                assertThat(request(in).get("op")).isEqualTo("admit");
                reply(out, verdict);
                assertThat(in.read()).isEqualTo(-1);
            })) {
                assertThrows(IOException.class, () -> server.client().admit(
                        new PolicyServiceClient.Proposal(PROPOSAL)));
            }
        }
    }

    @Test
    public void unsupportedOrMissingTokenVersionSendsNoAdmission() throws Exception {
        for (String token : new String[]{
                V2_TOKEN.replace("\"v\":2", "\"v\":3"),
                V2_TOKEN.replace("\"v\":2", "\"v\":1"),
                V2_TOKEN.replace("\"v\":2", "\"v\":\"2\""),
                V2_TOKEN.replace("\"v\":2,", ""),
                "{\"id\":\"1\",\"tag\":\"42\"}"}) {
            AtomicInteger drives = new AtomicInteger();
            try (LoopbackPolicyServer server = new LoopbackPolicyServer((in, out) -> {
                assertThat(request(in).get("op")).isEqualTo("drive");
                drives.incrementAndGet();
                reply(out, drive(0, PROJECTION, "{}").replace(V2_TOKEN, token));
                assertThat(in.read()).isEqualTo(-1);
            })) {
                assertThrows(IOException.class,
                        () -> server.client().admit(new PolicyServiceClient.Proposal(PROPOSAL)));
                assertThat(drives.get()).isEqualTo(1);
            }
        }
    }

    @Test
    public void invokeMatchesActionAndReturnsFreshVerdict() throws Exception {
        try (LoopbackPolicyServer server = new LoopbackPolicyServer((in, out) -> {
            Map<?, ?> invoke = request(in);
            assertThat(invoke).isEqualTo(Map.of("op", "invoke", "display", "driver",
                    "action", "applyWinterSetup"));
            reply(out, "{\"display\":\"driver\",\"mask\":0,\"trustworthy\":true,"
                    + "\"source\":\"delivered\",\"action\":\"applyWinterSetup\","
                    + "\"class\":\"DESTRUCTIVE\",\"decision\":\"CONFIRM\"}");
        })) {
            assertThat(server.client().invoke("applyWinterSetup").decision())
                    .isEqualTo(Decision.CONFIRM);
        }
    }

    @Test
    public void oneDeadlineCoversAllFragments() throws Exception {
        try (LoopbackPolicyServer server = new LoopbackPolicyServer((in, out) -> {
            request(in);
            out.writeByte(0);
            out.flush();
            Thread.sleep(150);
            out.writeByte(0);
            out.flush();
            Thread.sleep(150);
            out.writeByte(0);
            out.flush();
            Thread.sleep(150);
            out.writeByte(2);
            out.writeBytes("{}");
        })) {
            assertThrows(java.net.SocketTimeoutException.class,
                    () -> server.client().admit(new PolicyServiceClient.Proposal(PROPOSAL)));
        }
    }
}
