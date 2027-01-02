package dev.kehlchen.ultimatesmp.persistence.migration;

import dev.kehlchen.ultimatesmp.persistence.connection.SqlDialect;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

/**
 * One immutable schema step. Never edit a released migration: its checksum is stored and a change
 * stops the plugin. Add a new version instead.
 */
public record Migration(int version, String description, List<String> sqlite, List<String> mysql) {
    public Migration {
        if (version < 1) {
            throw new IllegalArgumentException("Migration version must be positive");
        }
        if (description == null || description.isBlank() || description.length() > 200) {
            throw new IllegalArgumentException("Migration description must have 1 to 200 characters");
        }
        sqlite = List.copyOf(sqlite);
        mysql = List.copyOf(mysql);
        if (sqlite.isEmpty() || mysql.isEmpty()) {
            throw new IllegalArgumentException("A migration needs statements for both backends");
        }
    }

    public List<String> statements(SqlDialect dialect) {
        return dialect == SqlDialect.SQLITE ? sqlite : mysql;
    }

    /** SHA-256 of this backend's statements, independent of line ending style. */
    public String checksum(SqlDialect dialect) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            for (String statement : statements(dialect)) {
                digest.update(statement.replace("\r\n", "\n").strip().getBytes(StandardCharsets.UTF_8));
                digest.update((byte) 0);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is required by the Java platform", ex);
        }
    }
}
