package dev.kehlchen.ultimatesmp.persistence.connection;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns raw configuration into a StorageConfig. Pure: no file or network access.
 *
 * <p>Missing keys get documented defaults. Invalid or unknown keys fail, so a typo cannot
 * silently change where data is written.
 */
public final class StorageConfigParser {
    private static final Set<String> KNOWN_KEYS = Set.of(
            "storage.type",
            "storage.sqlite.file",
            "storage.sqlite.busy-timeout-ms",
            "storage.sqlite.journal-mode",
            "storage.sqlite.synchronous",
            "storage.mysql.host",
            "storage.mysql.port",
            "storage.mysql.database",
            "storage.mysql.username",
            "storage.mysql.password",
            "storage.mysql.password-env",
            "storage.mysql.ssl-mode",
            "storage.mysql.allow-public-key-retrieval",
            "storage.mysql.connect-timeout-ms",
            "storage.mysql.socket-timeout-ms",
            "storage.mysql.transaction-isolation",
            "storage.mysql.max-connection-lifetime-seconds",
            "storage.mysql.migration-lock-timeout-seconds",
            "storage.executor.worker-threads",
            "storage.executor.queue-capacity",
            "storage.shutdown.drain-timeout-seconds");

    // Strict: these values become part of a JDBC URL, where '?', '/' or '&' would add options.
    private static final Pattern HOST = Pattern.compile("[A-Za-z0-9._-]{1,253}|\\[?[0-9a-fA-F:.]{2,45}\\]?");
    private static final Pattern DATABASE = Pattern.compile("[A-Za-z0-9_$-]{1,64}");
    private static final Pattern YAML_LOCATION = Pattern.compile("line (\\d+), column (\\d+)");

    private StorageConfigParser() {
    }

    /** @param environment resolves variables named by password-env */
    public static StorageConfig parse(ConfigSource source, UnaryOperator<String> environment) {
        Set<String> unknown = new TreeSet<>(source.storageKeys());
        unknown.removeAll(KNOWN_KEYS);
        if (!unknown.isEmpty()) {
            throw new StorageConfigException("Unknown configuration key(s) " + unknown + "; check for typos");
        }
        String type = choice(source, "storage.type", "sqlite", List.of("sqlite", "mysql", "mariadb"));
        SqlDialect dialect = type.equals("sqlite") ? SqlDialect.SQLITE : SqlDialect.MYSQL;
        return new StorageConfig(
                dialect,
                dialect == SqlDialect.SQLITE ? sqlite(source) : null,
                dialect == SqlDialect.MYSQL ? mysql(source, environment) : null,
                new StorageConfig.Executor(
                        integer(source, "storage.executor.worker-threads", 4, 1, 32),
                        integer(source, "storage.executor.queue-capacity", 256, 1, 100_000)),
                Duration.ofSeconds(integer(source, "storage.shutdown.drain-timeout-seconds", 10, 0, 300)));
    }

    /**
     * Only line and column of a YAML error. The full message quotes the broken line, which may be
     * the password line.
     */
    public static String yamlErrorLocation(String message) {
        Matcher matcher = YAML_LOCATION.matcher(message == null ? "" : message);
        String location = "unknown position";
        while (matcher.find()) {
            location = "line " + matcher.group(1) + ", column " + matcher.group(2);
        }
        return location;
    }

    private static StorageConfig.Sqlite sqlite(ConfigSource source) {
        String file = string(source, "storage.sqlite.file", "data/ultimatesmp.db");
        validateRelativeFile(file);
        return new StorageConfig.Sqlite(
                file,
                Duration.ofMillis(integer(source, "storage.sqlite.busy-timeout-ms", 5_000, 0, 600_000)),
                choice(source, "storage.sqlite.journal-mode", "wal",
                        List.of("wal", "delete", "truncate", "persist")).toUpperCase(Locale.ROOT),
                choice(source, "storage.sqlite.synchronous", "full",
                        List.of("full", "normal", "extra")).toUpperCase(Locale.ROOT));
    }

    private static void validateRelativeFile(String file) {
        String key = "storage.sqlite.file";
        // '?' and '#' start URI options; ':' covers drive letters, "file:" and ":memory:".
        if (file.isBlank() || file.chars().anyMatch(c -> "?#:*\"<>|".indexOf(c) >= 0 || c < 32)) {
            throw new StorageConfigException(key + " must be a plain file path without ? # : * \" < > |");
        }
        try {
            Path path = Path.of(file.replace('\\', '/'));
            Path normalized = path.normalize();
            if (path.isAbsolute() || normalized.startsWith("..") || normalized.toString().isEmpty()
                    || file.endsWith("/") || file.endsWith("\\")) {
                throw new StorageConfigException(
                        key + " must name a file inside the plugin data folder, got '" + file + "'");
            }
        } catch (InvalidPathException ex) {
            throw new StorageConfigException(key + " is not a valid path");
        }
    }

    private static StorageConfig.MySql mysql(ConfigSource source, UnaryOperator<String> environment) {
        String host = string(source, "storage.mysql.host", "localhost");
        if (!HOST.matcher(host).matches()) {
            throw new StorageConfigException("storage.mysql.host must be a host name or IP address");
        }
        String database = string(source, "storage.mysql.database", "ultimatesmp");
        if (!DATABASE.matcher(database).matches()) {
            throw new StorageConfigException("storage.mysql.database may only contain A-Z a-z 0-9 _ $ -");
        }
        String username = string(source, "storage.mysql.username", "ultimatesmp");
        if (username.isBlank()) {
            throw new StorageConfigException("storage.mysql.username must not be blank");
        }
        String password = string(source, "storage.mysql.password", "");
        String variable = string(source, "storage.mysql.password-env", "");
        if (!variable.isBlank()) {
            password = environment.apply(variable);
            if (password == null) {
                throw new StorageConfigException(
                        "storage.mysql.password-env names '" + variable + "', which is not set");
            }
        }
        return new StorageConfig.MySql(
                host,
                integer(source, "storage.mysql.port", 3306, 1, 65_535),
                database,
                username,
                new Secret(password),
                choice(source, "storage.mysql.ssl-mode", "disable",
                        List.of("disable", "trust", "verify-ca", "verify-full")),
                bool(source, "storage.mysql.allow-public-key-retrieval", false),
                Duration.ofMillis(integer(source, "storage.mysql.connect-timeout-ms", 10_000, 100, 600_000)),
                Duration.ofMillis(integer(source, "storage.mysql.socket-timeout-ms", 30_000, 0, 3_600_000)),
                choice(source, "storage.mysql.transaction-isolation", "repeatable-read",
                        List.of("read-committed", "repeatable-read", "serializable")),
                Duration.ofSeconds(
                        integer(source, "storage.mysql.max-connection-lifetime-seconds", 1_800, 30, 86_400)),
                Duration.ofSeconds(
                        integer(source, "storage.mysql.migration-lock-timeout-seconds", 30, 1, 3_600)));
    }

    private static String string(ConfigSource source, String key, String fallback) {
        Object value = source.get(key);
        if (value == null) {
            return fallback;
        }
        // YAML reads an unquoted numeric password as a number.
        if (value instanceof String || value instanceof Integer || value instanceof Long) {
            return value.toString();
        }
        throw new StorageConfigException(key + " must be text; put the value in quotes");
    }

    private static int integer(ConfigSource source, String key, int fallback, int min, int max) {
        Object value = source.get(key);
        if (value == null) {
            return fallback;
        }
        if (value instanceof Integer number && number >= min && number <= max) {
            return number;
        }
        throw new StorageConfigException(key + " must be a whole number from " + min + " to " + max);
    }

    private static boolean bool(ConfigSource source, String key, boolean fallback) {
        Object value = source.get(key);
        if (value == null) {
            return fallback;
        }
        if (value instanceof Boolean flag) {
            return flag;
        }
        throw new StorageConfigException(key + " must be true or false");
    }

    private static String choice(ConfigSource source, String key, String fallback, List<String> allowed) {
        String value = string(source, key, fallback).toLowerCase(Locale.ROOT);
        if (!allowed.contains(value)) {
            throw new StorageConfigException(key + " must be one of " + allowed);
        }
        return value;
    }
}
