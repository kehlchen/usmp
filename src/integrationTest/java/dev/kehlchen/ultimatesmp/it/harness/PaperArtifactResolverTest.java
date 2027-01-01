package dev.kehlchen.ultimatesmp.it.harness;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Security and reliability tests for {@link PaperArtifactResolver} against local loopback stubs. */
@Tag("harness")
class PaperArtifactResolverTest {
    private static final byte[] JAR = "not really a jar".getBytes(StandardCharsets.UTF_8);

    @TempDir
    Path temp;

    private HarnessConfig config(Map<String, String> extra) {
        Map<String, String> values = new HashMap<>();
        values.put("paperIt.cacheDir", temp.resolve("cache").toString());
        values.put("paperIt.workDir", temp.resolve("work").toString());
        values.put("paperIt.diagnosticsDir", temp.resolve("diagnostics").toString());
        extra.forEach((key, value) -> values.put("paperIt." + key, value));
        return HarnessConfig.from(values::get);
    }

    private PaperArtifactResolver localResolver(HarnessConfig config, Set<Integer> allowedPorts) {
        return localResolver(config, allowedPorts,
                PaperArtifactResolver.MAX_METADATA_BYTES, PaperArtifactResolver.MAX_JAR_BYTES);
    }

    private PaperArtifactResolver localResolver(
            HarnessConfig config, Set<Integer> allowedPorts, long maxMetadataBytes, long maxJarBytes) {
        return new PaperArtifactResolver(config, uri -> {
            if (!"http".equalsIgnoreCase(uri.getScheme())
                    || !"127.0.0.1".equals(uri.getHost())
                    || !allowedPorts.contains(uri.getPort())) {
                throw new IOException("Refusing unapproved stub URL: " + uri);
            }
        }, maxMetadataBytes, maxJarBytes);
    }

    /** Serves a two-build listing: 7 is BETA, 8 is ALPHA. */
    private HttpServer stubApi(String sha, List<String> requests) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
        String base = "http://127.0.0.1:" + server.getAddress().getPort();
        String builds = buildsJson(base + "/jar", sha);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            requests.add(path + " " + exchange.getRequestHeaders().getFirst("User-Agent"));
            byte[] body = path.equals("/jar") ? JAR : builds.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            try (var out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
        return server;
    }

    private static String buildsJson(String jarUrl, String sha) {
        return "[" + Stream.of("8:ALPHA", "7:BETA").map(entry -> entry.split(":"))
                .map(part -> "{\"id\":" + part[0] + ",\"channel\":\"" + part[1] + "\",\"downloads\":{"
                        + "\"server:default\":{\"url\":\"" + jarUrl + "\",\"checksums\":{\"sha256\":\""
                        + sha + "\"}}}}")
                .reduce((a, b) -> a + "," + b).orElseThrow() + "]";
    }

    private static String sha(byte[] data) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
    }

    private static void sendBytes(com.sun.net.httpserver.HttpExchange exchange, byte[] body, boolean chunked)
            throws IOException {
        exchange.sendResponseHeaders(200, chunked ? 0 : body.length);
        try (var out = exchange.getResponseBody()) {
            out.write(body);
        }
    }

    @Test
    void picksAllowedChannelVerifiesHashAndReusesPinnedCache() throws Exception {
        List<String> requests = new ArrayList<>();
        HttpServer api = stubApi(sha(JAR), requests);
        int port = api.getAddress().getPort();
        String url = "http://127.0.0.1:" + port;
        try {
            var latest = localResolver(config(Map.of("apiBaseUrl", url)), Set.of(port)).resolve();
            assertEquals("7", latest.build(), "ALPHA is not an allowed channel by default");
            assertTrue(requests.get(0).contains("ultimatesmp-integration-harness"), requests.get(0));
        } finally {
            api.stop(0);
        }
        // The stub is down now, so this can only succeed from the verified cache.
        var cached = new PaperArtifactResolver(config(Map.of("apiBaseUrl", url, "paperBuild", "7"))).resolve();
        assertEquals("cache", cached.source());
        assertTrue(Files.readString(temp.resolve("diagnostics/resolved-paper.properties")).contains("paperBuild=7"));
    }

    @Test
    void rejectsCorruptedDownloadAndLeavesNoPartialFile() throws Exception {
        HttpServer api = stubApi("00".repeat(32), new ArrayList<>());
        int port = api.getAddress().getPort();
        try {
            String url = "http://127.0.0.1:" + port;
            IOException failure = assertThrows(IOException.class,
                    () -> localResolver(config(Map.of("apiBaseUrl", url)), Set.of(port)).resolve());
            assertTrue(failure.getMessage().contains("SHA-256 mismatch"), failure.getMessage());
        } finally {
            api.stop(0);
        }
        assertNoCachedFiles();
    }

    @Test
    void defaultResolverRejectsNonApprovedApiEndpoints() {
        for (String url : new String[] {
                "http://fill.papermc.io",
                "https://evil.example",
                "https://fill.papermc.io.evil.example",
                "https://fill.papermc.io:8443",
                "https://user:pass@fill.papermc.io",
                "http://127.0.0.1:8080"
        }) {
            IOException failure = assertThrows(IOException.class,
                    () -> new PaperArtifactResolver(config(Map.of("apiBaseUrl", url))).resolve(), url);
            assertTrue(failure.getMessage().startsWith("Refusing "), failure.getMessage());
        }
    }

    @Test
    void rejectsUnapprovedDownloadHostWithoutContactingIt() throws Exception {
        AtomicInteger forbiddenHits = new AtomicInteger();
        HttpServer forbidden = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
        forbidden.createContext("/", exchange -> {
            forbiddenHits.incrementAndGet();
            sendBytes(exchange, JAR, false);
        });
        forbidden.start();

        HttpServer api = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
        String forbiddenJarUrl = "http://127.0.0.1:" + forbidden.getAddress().getPort() + "/jar";
        String body = buildsJson(forbiddenJarUrl, sha(JAR));
        api.createContext("/", exchange -> sendBytes(exchange, body.getBytes(StandardCharsets.UTF_8), false));
        api.start();

        try {
            int apiPort = api.getAddress().getPort();
            String url = "http://127.0.0.1:" + apiPort;
            IOException failure = assertThrows(IOException.class,
                    () -> localResolver(config(Map.of("apiBaseUrl", url)), Set.of(apiPort)).resolve());
            assertTrue(failure.getMessage().contains("Refusing unapproved stub URL"), failure.getMessage());
            assertEquals(0, forbiddenHits.get(), "forbidden host must never be contacted");
        } finally {
            api.stop(0);
            forbidden.stop(0);
        }
    }

    @Test
    void followsApprovedRedirect() throws Exception {
        String expectedSha = sha(JAR);
        HttpServer target = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
        target.createContext("/jar", exchange -> sendBytes(exchange, JAR, false));
        target.start();

        HttpServer api = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
        int apiPort = api.getAddress().getPort();
        int targetPort = target.getAddress().getPort();
        String apiBase = "http://127.0.0.1:" + apiPort;
        api.createContext("/v3/", exchange -> sendBytes(exchange,
                buildsJson(apiBase + "/redirect-ok", expectedSha).getBytes(StandardCharsets.UTF_8), false));
        api.createContext("/redirect-ok", exchange -> {
            exchange.getResponseHeaders().set("Location", "http://127.0.0.1:" + targetPort + "/jar");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        api.start();

        try {
            var resolved = localResolver(config(Map.of("apiBaseUrl", apiBase)), Set.of(apiPort, targetPort)).resolve();
            assertEquals(expectedSha, resolved.sha256());
        } finally {
            api.stop(0);
            target.stop(0);
        }
    }

    @Test
    void blocksRedirectToUnapprovedHostWithoutContactingIt() throws Exception {
        String expectedSha = sha(JAR);
        AtomicInteger forbiddenHits = new AtomicInteger();
        HttpServer forbidden = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
        forbidden.createContext("/", exchange -> {
            forbiddenHits.incrementAndGet();
            sendBytes(exchange, JAR, false);
        });
        forbidden.start();

        HttpServer api = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
        int apiPort = api.getAddress().getPort();
        int forbiddenPort = forbidden.getAddress().getPort();
        String apiBase = "http://127.0.0.1:" + apiPort;
        api.createContext("/bad/v3/", exchange -> sendBytes(exchange,
                buildsJson(apiBase + "/redirect-bad", expectedSha).getBytes(StandardCharsets.UTF_8), false));
        api.createContext("/redirect-bad", exchange -> {
            exchange.getResponseHeaders().set("Location", "http://127.0.0.1:" + forbiddenPort + "/jar");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        api.createContext("/api-redirect/v3/", exchange -> {
            exchange.getResponseHeaders().set("Location", "http://127.0.0.1:" + forbiddenPort + "/builds");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        api.start();

        try {
            IOException downloadRedirect = assertThrows(IOException.class,
                    () -> localResolver(config(Map.of("apiBaseUrl", apiBase + "/bad")), Set.of(apiPort)).resolve());
            assertTrue(downloadRedirect.getMessage().contains("Refusing unapproved stub URL"),
                    downloadRedirect.getMessage());

            IOException apiRedirect = assertThrows(IOException.class,
                    () -> localResolver(config(Map.of("apiBaseUrl", apiBase + "/api-redirect")), Set.of(apiPort))
                            .resolve());
            assertTrue(apiRedirect.getMessage().contains("Refusing unapproved stub URL"), apiRedirect.getMessage());
            assertEquals(0, forbiddenHits.get(), "redirect to forbidden host must be blocked before connecting");
            assertNoCachedFiles();
        } finally {
            api.stop(0);
            forbidden.stop(0);
        }
    }

    @Test
    void rejectsTooManyRedirectsAndMissingLocation() throws Exception {
        HttpServer api = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
        int port = api.getAddress().getPort();
        String base = "http://127.0.0.1:" + port;
        api.createContext("/loop/", exchange -> {
            exchange.getResponseHeaders().set("Location", base + "/loop/next");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        api.createContext("/missing/", exchange -> {
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        api.start();
        try {
            IOException loop = assertThrows(IOException.class,
                    () -> localResolver(config(Map.of("apiBaseUrl", base + "/loop")), Set.of(port)).resolve());
            assertTrue(loop.getMessage().contains("Too many redirects"), loop.getMessage());

            IOException missing = assertThrows(IOException.class,
                    () -> localResolver(config(Map.of("apiBaseUrl", base + "/missing")), Set.of(port)).resolve());
            assertTrue(missing.getMessage().contains("missing Location"), missing.getMessage());
        } finally {
            api.stop(0);
        }
    }

    @Test
    void rejectsOversizedMetadataResponseWithAndWithoutContentLength() throws Exception {
        String expectedSha = sha(JAR);
        HttpServer api = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
        int port = api.getAddress().getPort();
        String base = "http://127.0.0.1:" + port;
        byte[] body = buildsJson(base + "/jar", expectedSha).getBytes(StandardCharsets.UTF_8);
        api.createContext("/fixed/", exchange -> sendBytes(exchange, body, false));
        api.createContext("/chunked/", exchange -> sendBytes(exchange, body, true));
        api.start();
        try {
            long tooSmall = body.length - 1;
            IOException fixed = assertThrows(IOException.class,
                    () -> localResolver(config(Map.of("apiBaseUrl", base + "/fixed")), Set.of(port),
                            tooSmall, PaperArtifactResolver.MAX_JAR_BYTES).resolve());
            assertTrue(fixed.getMessage().contains("Content-Length") && fixed.getMessage().contains("exceeds limit"),
                    fixed.getMessage());

            IOException chunked = assertThrows(IOException.class,
                    () -> localResolver(config(Map.of("apiBaseUrl", base + "/chunked")), Set.of(port),
                            tooSmall, PaperArtifactResolver.MAX_JAR_BYTES).resolve());
            assertTrue(chunked.getMessage().contains("exceeds limit"), chunked.getMessage());
        } finally {
            api.stop(0);
        }
    }

    @Test
    void rejectsOversizedJarDownloadWithAndWithoutContentLengthAndLeavesNoPartialFile() throws Exception {
        String expectedSha = sha(JAR);
        HttpServer api = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
        int port = api.getAddress().getPort();
        String base = "http://127.0.0.1:" + port;
        api.createContext("/fixed/v3/", exchange -> sendBytes(exchange,
                buildsJson(base + "/jar-fixed", expectedSha).getBytes(StandardCharsets.UTF_8), false));
        api.createContext("/chunked/v3/", exchange -> sendBytes(exchange,
                buildsJson(base + "/jar-chunked", expectedSha).getBytes(StandardCharsets.UTF_8), false));
        api.createContext("/jar-fixed", exchange -> sendBytes(exchange, JAR, false));
        api.createContext("/jar-chunked", exchange -> sendBytes(exchange, JAR, true));
        api.start();
        try {
            long tooSmall = JAR.length - 1;
            IOException fixed = assertThrows(IOException.class,
                    () -> localResolver(config(Map.of("apiBaseUrl", base + "/fixed")), Set.of(port),
                            PaperArtifactResolver.MAX_METADATA_BYTES, tooSmall).resolve());
            assertTrue(fixed.getMessage().contains("Content-Length") && fixed.getMessage().contains("exceeds limit"),
                    fixed.getMessage());
            assertNoCachedFiles();

            IOException chunked = assertThrows(IOException.class,
                    () -> localResolver(config(Map.of("apiBaseUrl", base + "/chunked")), Set.of(port),
                            PaperArtifactResolver.MAX_METADATA_BYTES, tooSmall).resolve());
            assertTrue(chunked.getMessage().contains("exceeds limit"), chunked.getMessage());
            assertNoCachedFiles();

            // Exact limit must succeed.
            var exact = localResolver(config(Map.of("apiBaseUrl", base + "/chunked")), Set.of(port),
                    PaperArtifactResolver.MAX_METADATA_BYTES, JAR.length).resolve();
            assertEquals(expectedSha, exact.sha256());
        } finally {
            api.stop(0);
        }
    }

    private void assertNoCachedFiles() throws IOException {
        Path jars = temp.resolve("cache/jars");
        if (!Files.exists(jars)) {
            return;
        }
        try (Stream<Path> files = Files.list(jars)) {
            assertEquals(0, files.count());
        }
    }
}
