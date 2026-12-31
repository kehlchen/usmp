package dev.kehlchen.ultimatesmp.workflowtest;

import java.util.Objects;

/**
 * Deliberately flawed, isolated fixture for the codex-comment label test.
 * Located under docs/testing; it is not part of any Gradle source set.
 */
public final class CodexReviewLabelFindingFixture {
    private final String key;

    public CodexReviewLabelFindingFixture(String key) {
        this.key = Objects.requireNonNull(key, "key");
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof CodexReviewLabelFindingFixture that)) {
            return false;
        }
        return key.equals(that.key);
    }

    @Override
    public int hashCode() {
        return key.hashCode();
    }
}
