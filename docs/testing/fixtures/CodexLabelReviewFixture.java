package dev.kehlchen.ultimatesmp.workflowtest;

import java.util.Objects;

/**
 * Isolated review fixture for the Codex label workflow test.
 *
 * This file lives under docs/testing and is not compiled or loaded by USMP.
 */
public final class CodexLabelReviewFixture {
    private final String key;

    public CodexLabelReviewFixture(String key) {
        this.key = Objects.requireNonNull(key, "key");
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof CodexLabelReviewFixture that)) {
            return false;
        }
        return key.equals(that.key);
    }

    @Override
    public int hashCode() {
        return key.hashCode();
    }
}
