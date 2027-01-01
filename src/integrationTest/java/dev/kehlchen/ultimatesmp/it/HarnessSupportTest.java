package dev.kehlchen.ultimatesmp.it;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import dev.kehlchen.ultimatesmp.it.harness.HarnessConfig;
import dev.kehlchen.ultimatesmp.it.harness.LogInspector;
import dev.kehlchen.ultimatesmp.it.harness.PaperArtifactResolver;
import dev.kehlchen.ultimatesmp.it.harness.ServerDirectory;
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
import java.util.jar.JarFile;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Artifact resolution (against a local stub API), EULA gate, directory cleanup and packaging. */
@Tag("harness")
class HarnessSupportTest {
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

    /** Serves a two-build listing: 7 is BETA, 8 is ALPHA. */
    private HttpServer stubApi(String sha, List<String> requests) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
        String base = "http://127.0.0.1:" + server.getAddress().getPort();
        String builds = Stream.of("8:ALPHA", "7:BETA").map(entry -> entry.split(":"))
                .map(part -> "{\"id\":" + part[0] + ",\"channel\":\"" + part[1] + "\",\"downloads\":{"
                        + "\"server:default\":{\"url\":\"" + base + "/jar\",\"checksums\":{\"sha256\":\""
                        + sha + "\"}}}}")
                .reduce((a, b) -> a + "," + b).orElseThrow();
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            requests.add(path + " " + exchange.getRequestHeaders().getFirst("User-Agent"));
            byte[] body = path.equals("/jar") ? JAR : ("[" + builds + "]").getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            try (var out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
        return server;
    }

    private static String sha(byte[] data) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
    }

    @Test
    void picksAllowedChannelVerifiesHashAndReusesPinnedCache() throws Exception {
        List<String> requests = new ArrayList<>();
        HttpServer api = stubApi(sha(JAR), requests);
        String url = "http://127.0.0.1:" + api.getAddress().getPort();
        try {
            var latest = new PaperArtifactResolver(config(Map.of("apiBaseUrl", url))).resolve();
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
        try {
            String url = "http://127.0.0.1:" + api.getAddress().getPort();
            IOException failure = assertThrows(IOException.class,
                    () -> new PaperArtifactResolver(config(Map.of("apiBaseUrl", url))).resolve());
            assertTrue(failure.getMessage().contains("SHA-256 mismatch"), failure.getMessage());
        } finally {
            api.stop(0);
        }
        try (Stream<Path> files = Files.list(temp.resolve("cache/jars"))) {
            assertEquals(0, files.count());
        }
    }

    @Test
    void refusesToPrepareAServerWithoutExplicitEulaOptIn() {
        for (String value : new String[] {"", "false", "TRUE", "yes"}) {
            assertThrows(IllegalStateException.class,
                    () -> ServerDirectory.create(config(Map.of("acceptEula", value)), temp.resolve("x.jar")));
        }
        assertFalse(Files.exists(temp.resolve("work")), "nothing may be written without consent");
    }

    @Test
    void createsAnIsolatedDirectoryAndRemovesItEvenAfterFailure() throws Exception {
        Path plugin = Files.write(temp.resolve("plugin.jar"), JAR);
        HarnessConfig accepted = config(Map.of("acceptEula", "true"));
        Path[] created = new Path[1];
        assertThrows(IllegalStateException.class, () -> {
            try (ServerDirectory directory = ServerDirectory.create(accepted, plugin)) {
                created[0] = directory.path();
                assertEquals("eula=true\n", Files.readString(directory.path().resolve("eula.txt")));
                assertTrue(Files.readString(directory.path().resolve("server.properties"))
                        .contains("server-ip=127.0.0.1"));
                throw new IllegalStateException("simulated test failure");
            }
        });
        assertFalse(Files.exists(created[0]));
    }

    @Test
    void errorScanHonoursTheIgnorePattern() {
        List<String> log = List.of("[00:00:00 INFO]: fine", "[00:00:00 ERROR]: known noise",
                "java.lang.NullPointerException: x");
        assertEquals(2, LogInspector.unexpectedErrors(log, config(Map.of())).size());
        assertEquals(1, LogInspector.unexpectedErrors(log,
                config(Map.of("ignoreErrorPattern", "known noise"))).size());
    }

    @Test
    void errorScanRecognisesPaperSlashDelimitedLevels() {
        List<String> log = List.of(
                "[Server thread/INFO]: fine",
                "[Server thread/INFO]: an earlier ERROR was recovered",
                "[Server thread/ERROR]: a server error without an exception",
                "[Server thread/FATAL]: a fatal server error");
        assertEquals(List.of(log.get(2), log.get(3)), LogInspector.unexpectedErrors(log, config(Map.of())));
    }

    @Test
    void packagedPluginJarHasADescriptorPointingAtAnExistingClass() throws Exception {
        Path jar = config(Map.of("pluginJar", System.getProperty("paperIt.pluginJar", ""))).pluginJar();
        assertNotNull(jar, "paperIt.pluginJar must be set (Gradle does this)");
        try (JarFile file = new JarFile(jar.toFile())) {
            String yml = new String(file.getInputStream(file.getEntry("plugin.yml")).readAllBytes(),
                    StandardCharsets.UTF_8);
            assertTrue(yml.contains("name: UltimateSMP"), yml);
            String main = yml.lines().filter(line -> line.startsWith("main:")).findFirst().orElseThrow()
                    .substring(5).trim();
            assertNotNull(file.getEntry(main.replace('.', '/') + ".class"), main);
            assertFalse(yml.contains("${"), "descriptor placeholders must be expanded");
        }
    }
}
