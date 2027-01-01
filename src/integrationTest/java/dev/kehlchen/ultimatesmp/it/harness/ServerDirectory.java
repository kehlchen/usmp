package dev.kehlchen.ultimatesmp.it.harness;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** A disposable server directory below the work directory. It never points at an existing server. */
public final class ServerDirectory implements AutoCloseable {
    private final Path path;
    private final boolean keep;

    private ServerDirectory(Path path, boolean keep) {
        this.path = path;
        this.keep = keep;
    }

    /** Creates a fresh directory with minimal test settings and exactly one plugin. */
    public static ServerDirectory create(HarnessConfig config, Path pluginJar) throws IOException {
        if (!config.acceptEula()) {
            throw new IllegalStateException("The Minecraft EULA (https://aka.ms/MinecraftEULA) is not accepted. "
                    + "Read it, then pass -PpaperIt.acceptEula=true.");
        }
        Files.createDirectories(config.workDir());
        Path path = Files.createTempDirectory(config.workDir(), "server-");
        ServerDirectory directory = new ServerDirectory(path, config.keepServerDir());
        try {
            Files.writeString(path.resolve("eula.txt"), "eula=true\n");
            Files.writeString(path.resolve("server.properties"), String.join("\n",
                    "server-ip=127.0.0.1",
                    "server-port=" + port(config),
                    "online-mode=false",
                    "level-type=minecraft\\:flat",
                    "generate-structures=false",
                    "view-distance=3",
                    "simulation-distance=3",
                    "spawn-protection=0",
                    "max-players=1",
                    "enable-rcon=false",
                    "enable-query=false",
                    ""));
            Path plugins = Files.createDirectories(path.resolve("plugins"));
            Files.copy(pluginJar, plugins.resolve("UltimateSMP.jar"), StandardCopyOption.REPLACE_EXISTING);
            // No telemetry from throwaway test servers.
            Files.createDirectories(plugins.resolve("bStats"));
            Files.writeString(plugins.resolve("bStats/config.yml"),
                    "enabled: false\nserverUuid: 00000000-0000-0000-0000-000000000000\n");
            return directory;
        } catch (IOException | RuntimeException ex) {
            directory.close();
            throw ex;
        }
    }

    private static int port(HarnessConfig config) throws IOException {
        if (config.port() != 0) {
            return config.port();
        }
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            return socket.getLocalPort();
        }
    }

    public Path path() {
        return path;
    }

    @Override
    public void close() throws IOException {
        if (keep || !Files.exists(path)) {
            return;
        }
        List<Path> entries;
        try (Stream<Path> walk = Files.walk(path)) {
            entries = walk.sorted(Comparator.reverseOrder()).toList();
        }
        for (Path entry : entries) {
            Files.delete(entry);
        }
    }
}
