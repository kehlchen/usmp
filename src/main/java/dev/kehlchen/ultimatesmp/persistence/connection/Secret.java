package dev.kehlchen.ultimatesmp.persistence.connection;

import java.util.Objects;

/** A password that cannot end up in logs through toString(). */
public final class Secret {
    private final String value;

    public Secret(String value) {
        this.value = Objects.requireNonNull(value, "value");
    }

    /** Only for handing the value to a JDBC driver. */
    public String reveal() {
        return value;
    }

    /** Removes the secret from third-party text before it is logged. */
    public String redact(String text) {
        if (text == null) {
            return "";
        }
        return value.isEmpty() ? text : text.replace(value, "********");
    }

    @Override
    public String toString() {
        return "********";
    }
}
