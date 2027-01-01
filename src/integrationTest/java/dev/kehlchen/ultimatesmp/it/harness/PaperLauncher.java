package dev.kehlchen.ultimatesmp.it.harness;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Turns a resolved Paper JAR into a started, ready server process. */
public final class PaperLauncher {
    private final HarnessConfig config;
    private final Path paperJar;

    public PaperLauncher(HarnessConfig config, Path paperJar) {
        this.config = config;
        this.paperJar = paperJar;
    }

    /**
     * Starts Paper and returns only after it reported readiness and answered a console command.
     * On any failure the process is terminated before the exception propagates.
     */
    public ServerProcess boot(ServerDirectory directory, String runName) throws IOException, InterruptedException {
        List<String> command = new ArrayList<>();
        command.add(config.javaExecutable());
        command.add("-Xmx" + config.heap());
        // Paperclip keeps the Mojang JAR and libraries here, shared between runs.
        command.add("-DbundlerRepoDir=" + config.cacheDir().resolve("bundler"));
        command.addAll(config.jvmArgs());
        command.addAll(List.of("-jar", paperJar.toString(), "--nogui", "--nojline"));

        ServerProcess server = ServerProcess.start(command, directory.path(),
                config.diagnosticsDir().resolve(runName + ".log"), config.shutdownTimeout(), config.killGrace());
        boolean ready = false;
        try {
            server.awaitLine(config.readyPattern(), 0, config.startupTimeout(), "server readiness");
            server.roundTrip(config.commandTimeout());
            ready = true;
            return server;
        } finally {
            if (!ready) {
                server.close();
            }
        }
    }
}
