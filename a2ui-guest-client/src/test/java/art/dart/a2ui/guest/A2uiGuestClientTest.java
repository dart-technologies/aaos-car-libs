/* Copyright (C) 2026 Dart Technologies. Licensed under the Apache License, Version 2.0. */
package art.dart.a2ui.guest;

import static com.google.common.truth.Truth.assertThat;
import static org.junit.Assert.assertThrows;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

/** Robolectric runner: org.json is Android-framework on-device, real under Robolectric. */
@RunWith(RobolectricTestRunner.class)
public class A2uiGuestClientTest {

    @Test
    public void encodeShapeMatchesContract() {
        byte[] frame = A2uiFrame.encode("{\"a\":1}".getBytes());
        assertThat(frame.length).isEqualTo(4 + 7);
        assertThat(A2uiFrame.decodeLength(new byte[] {frame[0], frame[1], frame[2], frame[3]}))
                .isEqualTo(7);
    }

    @Test
    public void byteOrderIsBigEndian() {
        assertThat(A2uiFrame.decodeLength(new byte[] {0x01, 0x02, 0x03, 0x04}))
                .isEqualTo(0x01020304);
    }

    @Test
    public void oversizeRefusesWithoutOutput() {
        assertThrows(IllegalArgumentException.class,
                () -> A2uiFrame.encode(new byte[A2uiFrame.FRAME_CAP + 1]));
    }

    @Test
    public void oversizeReplyRefusesBeforeReadingPayload() throws Exception {
        assertReplyLengthRejected(A2uiFrame.REPLY_CAP + 1);
    }

    @Test
    public void unsignedReplyLengthRefusesBeforeAllocation() throws Exception {
        assertReplyLengthRejected(0x80000000);
    }

    private static void assertReplyLengthRejected(int length) throws Exception {
        try (ServerSocket server = new ServerSocket(0);
                A2uiGuestClient client = new A2uiGuestClient("127.0.0.1", server.getLocalPort(), 5000);
                Socket peer = server.accept()) {
            DataOutputStream output = new DataOutputStream(peer.getOutputStream());
            output.writeInt(length);
            output.flush();
            IOException error = assertThrows(IOException.class,
                    () -> client.transactRaw(new JSONObject()));
            assertThat(error).hasMessageThat().contains("reply prefix "
                    + Integer.toUnsignedString(length) + " exceeds " + A2uiFrame.REPLY_CAP);
        }
    }

    @Test
    public void extractProjectionIsVerbatim() throws Exception {
        String reply = "{\"display\":\"driver\",\"projection\":{\"a\":[1,{\"b\":\"x}\"}]},"
                + "\"s\":\"q\\\"{\",\"decisions\":{}}";
        assertThat(A2uiGuestClient.extractProjection(reply.getBytes("UTF-8")))
                .isEqualTo("{\"a\":[1,{\"b\":\"x}\"}]}");
        assertThat(A2uiGuestClient.extractProjection("{\"n\":1}".getBytes("UTF-8"))).isNull();
    }

    @Test
    public void extractProjectionIgnoresShadowingStringsAndNestedKeys() {
        String projection = "[ {\"label\":\"café \\\\\\\" [ }\"}, -1.2e+3, null, false ]";
        String decoys = "\"message\":\"literal \\\"projection\\\":{}\","
                + "\"other\\\"projection\":{\"decoy\":1},"
                + "\"nested\":[{\"projection\":{\"decoy\":2}}]";
        String reply = "{" + decoys + ",\n \"projection\" \t:\r\n " + projection + " }";
        assertThat(A2uiGuestClient.extractProjection(reply.getBytes(StandardCharsets.UTF_8)))
                .isEqualTo(projection);
        assertThat(A2uiGuestClient.extractProjection(
                ("{" + decoys + "}").getBytes(StandardCharsets.UTF_8))).isNull();
    }

    @Test
    public void extractProjectionRejectsMalformedOrAmbiguousReplies() {
        for (String reply : new String[] {
                "[{\"projection\":{}}]",
                "{\"projection\":true}",
                "{\"projection\":[{]}]}",
                "{\"projection\":[1,]}",
                "{\"projection\":{},\"broken\":}",
                "{\"projection\":{}} extra",
                "{\"projection\":{},\"project\\u0069on\":[]}"
        }) {
            assertThat(A2uiGuestClient.extractProjection(reply.getBytes(StandardCharsets.UTF_8)))
                    .isNull();
        }
        assertThat(A2uiGuestClient.extractProjection(
                "{\"project\\u0069on\":{ }}".getBytes(StandardCharsets.UTF_8))).isEqualTo("{ }");
    }

    @Test
    public void loopbackDriveAndAdmit() throws Exception {
        String projection = "{\"root\":{\"id\":\"root\",\"children\":[\"store\"]}}";
        String reply = new JSONObject()
                .put("display", "driver")
                .put("mask", 0)
                .put("projection", new JSONObject(projection))
                .put("decisions", new JSONObject().put("store", "CONFIRM"))
                .put("token", new JSONObject().put("id", "7").put("tag", "12345"))
                .toString();
        ArrayBlockingQueue<String> seenAdmit = new ArrayBlockingQueue<>(1);
        ServerSocket server = new ServerSocket(0);
        Thread worker = new Thread(() -> {
            try (java.net.Socket sock = server.accept()) {
                DataInputStream input = new DataInputStream(sock.getInputStream());
                DataOutputStream output = new DataOutputStream(sock.getOutputStream());
                for (int i = 0; i < 2; i++) {
                    byte[] prefix = new byte[4];
                    input.readFully(prefix);
                    byte[] request = new byte[A2uiFrame.decodeLength(prefix)];
                    if (request.length > 0) {
                        input.readFully(request);
                    }
                    String body = new String(request, "UTF-8");
                    if (body.contains("\"op\"") && body.contains("admit")) {
                        seenAdmit.offer(body);
                        output.write(A2uiFrame.encode("{\"admit\":\"allow\"}".getBytes("UTF-8")));
                    } else {
                        output.write(A2uiFrame.encode(reply.getBytes("UTF-8")));
                    }
                    output.flush();
                }
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        worker.setDaemon(true);
        worker.start();
        try (A2uiGuestClient client = new A2uiGuestClient("127.0.0.1", server.getLocalPort(), 5000)) {
            byte[] raw = client.transactRaw(new JSONObject().put("surfaceId", "s"));
            JSONObject parsed = new JSONObject(new String(raw, "UTF-8"));
            assertThat(parsed.getJSONObject("token").getString("id")).isEqualTo("7");
            String verbatim = A2uiGuestClient.extractProjection(raw);
            assertThat(verbatim).isNotNull();
            JSONObject admitted = client.admit(parsed.getJSONObject("token"), verbatim);
            assertThat(admitted.getString("admit")).isEqualTo("allow");
            // The stub saw the exact substring the daemon sent.
            String seen = seenAdmit.poll(5, TimeUnit.SECONDS);
            assertThat(seen).isNotNull();
            assertThat(new JSONObject(seen).getString("projection")).isEqualTo(projection);
        } finally {
            server.close();
        }
    }
}
