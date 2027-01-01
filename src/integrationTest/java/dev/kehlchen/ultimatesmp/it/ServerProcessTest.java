package dev.kehlchen.ultimatesmp.it;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.ultimatesmp.it.harness.ServerFailure;
import dev.kehlchen.ultimatesmp.it.harness.ServerProcess;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

/** Verifies process handling against {@link FakeServer}; no Paper, network or EULA involved. */
@Tag("harness")
@Timeout(60)
class ServerProcessTest {
    private static final Pattern READY = Pattern.compile("Done \\(");
    private static final Duration GENEROUS = Duration.ofSeconds(20);

    @TempDir
    Path directory;

    private ServerProcess start(String mode, Duration shutdownTimeout) throws IOException, URISyntaxException {
        String classes = Path.of(FakeServer.class.getProtectionDomain().getCodeSource().getLocation().toURI())
                .toString();
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        return ServerProcess.start(List.of(java, "-cp", classes, FakeServer.class.getName(), mode),
                directory, directory.resolve("server.log"), shutdownTimeout, Duration.ofSeconds(2));
    }

    @Test
    void startsAnswersAndStopsCleanly() throws Exception {
        try (ServerProcess server = start("normal", GENEROUS)) {
            server.awaitLine(READY, 0, GENEROUS, "readiness");
            server.roundTrip(GENEROUS);
            assertEquals(new ServerProcess.Exit(0, false), server.stop());
            assertTrue(server.lines().contains("diagnostic on stderr"), "stderr must be captured");
            assertTrue(server.lines().stream().noneMatch(line -> line.contains("\u001B")), "ANSI is stripped");
        }
        assertTrue(Files.readString(directory.resolve("server.log")).contains("Stopping server"));
    }

    @Test
    void reportsUnexpectedTerminationWithExitCodeAndLog() throws Exception {
        try (ServerProcess server = start("crash", GENEROUS)) {
            ServerFailure failure = assertThrows(ServerFailure.class,
                    () -> server.awaitLine(READY, 0, GENEROUS, "readiness"));
            assertTrue(failure.getMessage().contains("exit code 3"), failure.getMessage());
            assertTrue(failure.getMessage().contains("boom"), failure.getMessage());
        }
    }

    @Test
    void enforcesStartupTimeoutAndKillsTheProcess() throws Exception {
        ServerProcess server = start("hang-startup", Duration.ofMillis(300));
        try (server) {
            ServerFailure failure = assertThrows(ServerFailure.class,
                    () -> server.awaitLine(READY, 0, Duration.ofMillis(500), "readiness"));
            assertTrue(failure.getMessage().startsWith("Timed out"), failure.getMessage());
        }
        assertFalse(server.isAlive());
    }

    @Test
    void forcesTerminationWhenStopAndSigtermAreIgnored() throws Exception {
        try (ServerProcess server = start("ignore-stop", Duration.ofMillis(300))) {
            server.awaitLine(READY, 0, GENEROUS, "readiness");
            assertTrue(server.stop().forced());
            assertFalse(server.isAlive());
        }
    }

    @Test
    void cleansUpProcessAndThreadsWhenTheTestBodyFails() throws Exception {
        ServerProcess server = start("normal", GENEROUS);
        assertThrows(IllegalStateException.class, () -> {
            try (server) {
                server.awaitLine(READY, 0, GENEROUS, "readiness");
                throw new IllegalStateException("simulated test failure");
            }
        });
        assertFalse(server.isAlive());
        assertTrue(Thread.getAllStackTraces().keySet().stream()
                .noneMatch(thread -> thread.getName().startsWith("paper-it-") && thread.isAlive()), "thread leak");
    }
}
