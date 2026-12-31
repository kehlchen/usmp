package dev.kehlchen.ultimatesmp.api.module;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ModuleIdTest {
    @ParameterizedTest
    @ValueSource(strings = {"ab", "core", "death-protection", "player_activity", "module-123"})
    void acceptsValidIdentifiers(String raw) {
        ModuleId id = ModuleId.of(raw);
        assertEquals(raw, id.value());
        assertEquals(raw, id.toString());
    }

    @Test
    void rejectsNullIdentifier() {
        assertThrows(NullPointerException.class, () -> ModuleId.of(null));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            " ",
            "a",
            "Core",
            " core",
            "core ",
            "1core",
            "-core",
            "_core",
            "core.module",
            "core:module",
            "core/module"
    })
    void rejectsInvalidIdentifiersWithoutSilentNormalization(String raw) {
        assertThrows(IllegalArgumentException.class, () -> ModuleId.of(raw));
    }

    @Test
    void rejectsIdentifiersLongerThan64Characters() {
        String overLimit = "a" + "b".repeat(64);
        assertEquals(65, overLimit.length());
        assertThrows(IllegalArgumentException.class, () -> ModuleId.of(overLimit));
    }
}
