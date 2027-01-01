package dev.kehlchen.ultimatesmp.it.harness;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * Immutable harness settings. Every value comes from a {@code paperIt.*} system property, which
 * Gradle forwards from project properties of the same name (see docs/TEST_STRATEGY.md).
 */
public record HarnessConfig(
        String minecraftVersion,
        int paperBuild,
        String paperSha256,
        List<String> channels,
        String apiBaseUrl,
        String userAgent,
        Path paperJar,
        Path pluginJar,
        Path cacheDir,
        Path workDir,
        Path diagnosticsDir,
        String javaExecutable,
        String heap,
        List<String> jvmArgs,
        int port,
        boolean keepServerDir,
        boolean acceptEula,
        Duration startupTimeout,
        Duration shutdownTimeout,
        Duration killGrace,
        Duration commandTimeout,
        Duration downloadTimeout,
        Pattern readyPattern,
        Pattern errorPattern,
        Pattern ignoreErrorPattern) {

    public static HarnessConfig fromSystemProperties() {
        return from(System::getProperty);
    }

    /** Builds a configuration from an arbitrary lookup; blank values count as unset. */
    public static HarnessConfig from(Function<String, String> lookup) {
        Function<String, String> get = key -> {
            String value = lookup.apply("paperIt." + key);
            return value == null || value.isBlank() ? null : value.trim();
        };
        String ignore = get.apply("ignoreErrorPattern");
        String paperJar = get.apply("paperJar");
        String pluginJar = get.apply("pluginJar");
        String jvmArgs = get.apply("jvmArgs");
        return new HarnessConfig(
                or(get.apply("minecraftVersion"), "26.4.1"),
                Integer.parseInt(or(get.apply("paperBuild"), "0")),
                get.apply("paperSha256"),
                List.of(or(get.apply("channels"), "RECOMMENDED,STABLE,BETA").split("\\s*,\\s*")),
                or(get.apply("apiBaseUrl"), "https://fill.papermc.io"),
                or(get.apply("userAgent"),
                        "ultimatesmp-integration-harness/1.0 (https://github.com/kehlchen/usmp)"),
                paperJar == null ? null : Path.of(paperJar).toAbsolutePath(),
                pluginJar == null ? null : Path.of(pluginJar).toAbsolutePath(),
                path(get.apply("cacheDir"), ".gradle/paper-it-cache"),
                path(get.apply("workDir"), "build/paper-it/work"),
                path(get.apply("diagnosticsDir"), "build/paper-it/diagnostics"),
                or(get.apply("javaExecutable"),
                        Path.of(System.getProperty("java.home"), "bin", "java").toString()),
                or(get.apply("heap"), "1G"),
                jvmArgs == null ? List.of() : Arrays.asList(jvmArgs.split("\\s+")),
                Integer.parseInt(or(get.apply("port"), "0")),
                Boolean.parseBoolean(get.apply("keepServerDir")),
                // Deliberately strict: only the exact word "true" accepts the Minecraft EULA.
                "true".equals(get.apply("acceptEula")),
                seconds(get.apply("startupTimeoutSeconds"), 300),
                seconds(get.apply("shutdownTimeoutSeconds"), 60),
                seconds(get.apply("killGraceSeconds"), 10),
                seconds(get.apply("commandTimeoutSeconds"), 30),
                seconds(get.apply("downloadTimeoutSeconds"), 300),
                Pattern.compile(or(get.apply("readyPattern"), "Done \\([^)]*\\)! For help")),
                Pattern.compile(or(get.apply("errorPattern"),
                        "[\\s/](ERROR|FATAL)\\]|Exception\\b|Caused by:")),
                ignore == null ? null : Pattern.compile(ignore));
    }

    private static String or(String value, String fallback) {
        return value == null ? fallback : value;
    }

    private static Path path(String value, String fallback) {
        return Path.of(or(value, fallback)).toAbsolutePath();
    }

    private static Duration seconds(String value, long fallback) {
        long parsed = value == null ? fallback : Long.parseLong(value);
        if (parsed <= 0) {
            throw new IllegalArgumentException("Timeouts must be positive, got " + parsed);
        }
        return Duration.ofSeconds(parsed);
    }
}
