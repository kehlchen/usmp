package dev.kehlchen.ultimatesmp.it;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.ultimatesmp.it.harness.HarnessConfig;
import dev.kehlchen.ultimatesmp.it.harness.LogInspector;
import dev.kehlchen.ultimatesmp.it.harness.ServerDirectory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.jar.JarFile;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** EULA gate, directory cleanup, error log scan and packaging checks. */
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
