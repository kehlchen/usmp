package dev.kehlchen.ultimatesmp.persistence.migration;

import java.util.List;

/** The released schema. Gameplay modules add migrations here with the next version. */
public final class CoreMigrations {
    public static final String HISTORY_TABLE = "usmp_schema_history";

    private CoreMigrations() {
    }

    public static List<Migration> all() {
        String history = """
                CREATE TABLE IF NOT EXISTS usmp_schema_history (
                    version INTEGER NOT NULL PRIMARY KEY,
                    description VARCHAR(200) NOT NULL,
                    checksum CHAR(64) NOT NULL,
                    installed_at BIGINT NOT NULL,
                    success INTEGER NOT NULL
                )""";
        return List.of(new Migration(
                1,
                "create schema history",
                List.of(history),
                List.of(history + " ENGINE=InnoDB DEFAULT CHARSET=utf8mb4")));
    }
}
