package dev.imsb.sb.net;

import dev.imsb.sb.util.Codec;
import dev.imsb.sb.util.SecurityBridge;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.CountDownLatch;

/**
 * Local TCP endpoint that walks a client through the ticket handshake.
 */
public final class TicketServer {
    private static final int PORT = 8080;
    private static final String LOG = "[sb/tcp] ";
    private static final int READ_BUFFER = 1024;

    private static final byte[] GREETING = Codec.hex("0b0000002f00000003030201");
    private static final byte[] CHALLENGE = Codec.hex("040000002e00");
    private static final byte[] GRANT_HEAD = Codec.hex("7f0000001c000000075355434345535300000060");
    private static final byte[] PROFILE_ACK = Codec.hex("140000002c0000000bc2a7626b77786478c2a77200");
    private static final byte[] CLOSING = Codec.hex(
            "68000000199fdc8b1f6d7889be64506d8c9ff7afc50cb54ae76a6269635982817a252d7a490ef8e4c43c829da659e79e89cca36789839a30f49220e78b5fc165ba9baae545000000206138346335643666613438393164663233303865666237333538643532616636");

    private static final String SESSION_TAG = Codec.text("U3Bhcmt5S1I=");
    private static final String AVATAR_URL = Codec.text("aHR0cHM6Ly9pLmltZ3VyLmNvbS9hQUQxdkRiLmpwZWc=");

    private static final byte[] PROFILE_TAIL = Codec.join(
            Codec.be32(SESSION_TAG.length()),
            Codec.ascii(SESSION_TAG),
            Codec.le32(40),
            Codec.le32(27),
            new byte[]{(byte) AVATAR_URL.length()},
            Codec.ascii(AVATAR_URL));

    private static final byte[] GRANT = Codec.join(GRANT_HEAD, ticketPayload(), PROFILE_TAIL);

    private TicketServer() {
    }

    private static byte[] ticketPayload() {
        Instant expiry = Instant.now()
                .plus(6767, ChronoUnit.DAYS)
                .plus(6767, ChronoUnit.HOURS)
                .plus(6767, ChronoUnit.MINUTES);
        String body = String.join("+",
                "Beta",
                DateTimeFormatter.ISO_INSTANT.format(expiry),
                "67");
        return SecurityBridge.seal(body).getBytes(StandardCharsets.UTF_8);
    }

    public static void start() {
        CountDownLatch ready = new CountDownLatch(1);
        System.out.println(LOG + "starting...");

        Thread worker = new Thread(() -> acceptLoop(ready), "sb-ticket");
        worker.setDaemon(true);
        worker.start();

        try {
            ready.await();
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted while starting the ticket endpoint", interrupted);
        }
        System.out.println(LOG + "ready on port " + PORT);
    }

    private static void acceptLoop(CountDownLatch ready) {
        try (ServerSocket listener = new ServerSocket(PORT)) {
            ready.countDown();

            while (!Thread.currentThread().isInterrupted()) {
                try {
                    Socket peer = listener.accept();
                    Thread session = new Thread(() -> handle(peer), "sb-ticket-session");
                    session.setDaemon(true);
                    session.start();
                } catch (Exception failure) {
                    if (!listener.isClosed()) {
                        System.err.println(LOG + "accept failed: " + failure.getMessage());
                    }
                }
            }
        } catch (Exception failure) {
            throw new IllegalStateException("could not open the ticket endpoint", failure);
        }
    }

    private static void handle(Socket peer) {
        try (Socket socket = peer;
             InputStream in = socket.getInputStream();
             OutputStream out = socket.getOutputStream()) {
            byte[] buffer = new byte[READ_BUFFER];

            if (in.read(buffer) == -1) {
                return;
            }
            out.write(GREETING);
            out.flush();

            if (in.read(buffer) == -1) {
                return;
            }
            out.write(CHALLENGE);
            out.flush();
            out.write(GRANT);
            out.flush();
            out.write(PROFILE_ACK);
            out.flush();

            if (in.read(buffer) == -1) {
                return;
            }
            out.write(CLOSING);
            out.flush();

            System.out.println(LOG + "handshake completed.");
        } catch (Exception failure) {
            System.err.println(LOG + "handshake aborted: " + failure.getMessage());
        }
    }
}
