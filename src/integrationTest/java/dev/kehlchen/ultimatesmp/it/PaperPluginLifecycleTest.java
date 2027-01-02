package dev.kehlchen.ultimatesmp.it;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.ultimatesmp.it.harness.HarnessConfig;
import dev.kehlchen.ultimatesmp.it.harness.LogInspector;
import dev.kehlchen.ultimatesmp.it.harness.PaperArtifactResolver;
import dev.kehlchen.ultimatesmp.it.harness.PaperLauncher;
import dev.kehlchen.ultimatesmp.it.harness.ServerDirectory;
import dev.kehlchen.ultimatesmp.it.harness.ServerProcess;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * Runtime behaviour of the packaged plugin on a REAL Paper server. Assertions match only messages
 * that Ultimate SMP logs itself, never the wording of Paper's own lifecycle messages.
 */
@Tag("paper")
@Timeout(900)
class PaperPluginLifecycleTest {
    private static final String ENABLED = "UltimateSMP core foundation enabled (1 module(s): [core])";
    private static final String CORE_ACTIVE = "Core Foundation module active";
    private static final String CORE_DISABLED = "Core Foundation module disabled.";
    private static final String DISABLED = "UltimateSMP core foundation disabled cleanly (2 disabled, 2 unloaded)";
    private static final String PERSISTENCE_READY =
            "UltimateSMP persistence ready; enabled modules: [core, persistence]";

    private static HarnessConfig config;
    private static PaperLauncher launcher;

    @BeforeAll
    static void resolvePaper() throws Exception {
        config = HarnessConfig.fromSystemProperties();
        assertNotNull(config.pluginJar(), "paperIt.pluginJar must be set (Gradle does this)");
        launcher = new PaperLauncher(config, new PaperArtifactResolver(config).resolve().jar());
    }

    @Test
    void enablesAndDisablesCleanly() throws Exception {
        try (ServerDirectory directory = ServerDirectory.create(config, config.pluginJar())) {
            runOnce(directory, "enable-disable");
        }
    }

    @Test
    void restartsInTheSameDirectoryWithoutDuplicateRegistrations() throws Exception {
        try (ServerDirectory directory = ServerDirectory.create(config, config.pluginJar())) {
            runOnce(directory, "restart-first");
            // A second clean run proves world locks, port and registrations were released.
            runOnce(directory, "restart-second");
        }
    }

    @Test
    void reportsAPluginThatCannotBeLoaded() throws Exception {
        Path broken = Files.createTempFile("usmp-broken-", ".jar");
        try {
            breakMainClass(config.pluginJar(), broken);
            try (ServerDirectory directory = ServerDirectory.create(config, broken);
                    ServerProcess server = launcher.boot(directory, "broken-plugin")) {
                server.stop();
                List<String> log = server.lines();
                assertEquals(0, LogInspector.count(log, ENABLED));
                assertFalse(LogInspector.unexpectedErrors(log, config).isEmpty(),
                        "a broken plugin must be visible in the diagnostics:\n" + String.join("\n", log));
            }
        } finally {
            Files.delete(broken);
        }
    }

    @Test
    void disablesItselfWhenTheConfigurationIsInvalid() throws Exception {
        expectStartupFailure("storage:\n  type: postgres\n",
                "UltimateSMP configuration error: storage.type", "invalid-config");
    }

    @Test
    void disablesItselfWithoutFallbackWhenMysqlIsUnreachable() throws Exception {
        expectStartupFailure("storage:\n  type: mysql\n  mysql:\n    port: 1\n",
                "UltimateSMP could not start persistence", "mysql-unreachable");
    }

    private void expectStartupFailure(String configYml, String message, String runName) throws Exception {
        try (ServerDirectory directory = ServerDirectory.create(config, config.pluginJar())) {
            Path data = Files.createDirectories(directory.path().resolve("plugins/UltimateSMP"));
            Files.writeString(data.resolve("config.yml"), configYml);
            try (ServerProcess server = launcher.boot(directory, runName)) {
                server.awaitLine(Pattern.compile(Pattern.quote(message)), 0, Duration.ofSeconds(60), message);
                server.roundTrip(Duration.ofSeconds(30));
                server.stop();
                assertEquals(0, LogInspector.count(server.lines(), PERSISTENCE_READY));
                assertFalse(Files.exists(data.resolve("data/ultimatesmp.db")), "no SQLite fallback");
            }
        }
    }

    private void runOnce(ServerDirectory directory, String runName) throws Exception {
        try (ServerProcess server = launcher.boot(directory, runName)) {
            assertOnce(server.lines(), ENABLED);
            assertOnce(server.lines(), CORE_ACTIVE);
            // Persistence starts in the background, possibly after the server reports "Done".
            server.awaitLine(Pattern.compile(Pattern.quote(PERSISTENCE_READY)), 0, Duration.ofSeconds(60),
                    "the database becoming ready");
            assertTrue(Files.isRegularFile(directory.path().resolve("plugins/UltimateSMP/data/ultimatesmp.db")));
            assertEquals(0, LogInspector.count(server.lines(), CORE_DISABLED), "disabled too early");

            ServerProcess.Exit exit = server.stop();
            assertEquals(new ServerProcess.Exit(0, false), exit, "unclean shutdown, see " + runName + ".log");
            assertOnce(server.lines(), CORE_DISABLED);
            assertOnce(server.lines(), DISABLED);
            assertEquals(List.of(), LogInspector.unexpectedErrors(server.lines(), config),
                    "unexpected errors, see " + runName + ".log");
        }
    }

    private static void assertOnce(List<String> log, String fragment) {
        assertEquals(1, LogInspector.count(log, fragment),
                () -> "expected exactly once: " + fragment + "\n" + String.join("\n", log));
    }

    /** Copies the plugin but points {@code main:} at a class that does not exist. */
    private static void breakMainClass(Path source, Path target) throws IOException {
        try (JarFile in = new JarFile(source.toFile());
                OutputStream file = Files.newOutputStream(target);
                JarOutputStream out = new JarOutputStream(file)) {
            for (JarEntry entry : in.stream().toList()) {
                out.putNextEntry(new JarEntry(entry.getName()));
                try (InputStream data = in.getInputStream(entry)) {
                    if (entry.getName().equals("plugin.yml")) {
                        String yml = new String(data.readAllBytes(), StandardCharsets.UTF_8);
                        out.write(yml.replaceAll("(?m)^main:.*$", "main: dev.kehlchen.missing.Plugin")
                                .getBytes(StandardCharsets.UTF_8));
                    } else {
                        data.transferTo(out);
                    }
                }
                out.closeEntry();
            }
        }
    }
}
