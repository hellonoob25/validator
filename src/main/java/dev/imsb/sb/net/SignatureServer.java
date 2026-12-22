package dev.imsb.sb.net;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import dev.imsb.sb.util.ArchiveDigest;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;

/**
 * Local HTTP facade that answers integrity and protection probes from the client.
 */
public final class SignatureServer {
    private static final int PORT = 7565;
    private static final String LOG = "[sb/http] ";

    private SignatureServer() {
    }

    public static void start() {
        CountDownLatch ready = new CountDownLatch(1);
        System.out.println(LOG + "hashing module archive...");

        String signature = hashArchive();
        Thread worker = new Thread(() -> serve(ready, signature), "sb-http");
        worker.setDaemon(true);
        worker.start();

        try {
            ready.await();
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted while starting the http endpoint", interrupted);
        }
        System.out.println(LOG + "ready on port " + PORT);
    }

    private static String hashArchive() {
        try {
            File archive = ArchiveDigest.locateArchive();
            if (archive == null) {
                throw new IllegalStateException("module archive was not found in the mods directory");
            }
            return ArchiveDigest.md5(archive);
        } catch (Exception failure) {
            throw new IllegalStateException("could not compute the module archive digest", failure);
        }
    }

    private static void serve(CountDownLatch ready, String signature) {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
            server.createContext("/api/v1/client/signature", exchange -> reply(exchange, signature));
            server.createContext("/api/v2/protection/manage", exchange -> reply(exchange, ""));
            server.createContext("/api/v2/protection/table", exchange -> reply(exchange, ""));
            server.createContext("/api/v1/client/report", exchange -> reply(exchange, ""));
            server.setExecutor(Executors.newCachedThreadPool());
            server.start();
            ready.countDown();
        } catch (IOException failure) {
            throw new IllegalStateException("could not bind the http endpoint", failure);
        }
    }

    private static void reply(HttpExchange exchange, String body) throws IOException {
        byte[] payload = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(200, payload.length == 0 ? -1 : payload.length);
        try (OutputStream out = exchange.getResponseBody()) {
            if (payload.length > 0) {
                out.write(payload);
            }
        } finally {
            exchange.close();
        }
    }
}
