package dev.kehlchen.ultimatesmp.api.module;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Immutable, validated identifier for a runtime module.
 *
 * <p>Identifiers must be lowercase, start with an ASCII letter, and use only
 * {@code a-z}, {@code 0-9}, {@code _}, or {@code -} with a length of 2 to 64 characters.
 * Input is never silently normalized so colliding names cannot mask configuration errors.
 */
public record ModuleId(String value) implements Comparable<ModuleId> {
    private static final Pattern VALID_PATTERN = Pattern.compile("^[a-z][a-z0-9_-]{1,63}$");

    public ModuleId {
        Objects.requireNonNull(value, "ModuleId value must not be null");
        if (!VALID_PATTERN.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "Invalid module ID '" + value + "': expected 2-64 lowercase chars matching ^[a-z][a-z0-9_-]{1,63}$");
        }
    }

    /**
     * Creates a validated {@link ModuleId} from its string representation.
     */
    public static ModuleId of(String value) {
        return new ModuleId(value);
    }

    @Override
    public int compareTo(ModuleId other) {
        return this.value.compareTo(other.value);
    }

    @Override
    public String toString() {
        return value;
    }
}
