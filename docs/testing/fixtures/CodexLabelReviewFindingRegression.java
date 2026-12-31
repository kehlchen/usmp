package dev.kehlchen.ultimatesmp.workflowtest;

import java.util.Objects;

/**
 * Deliberately flawed fixture used only to test the codex-comment label.
 * This file lives under docs/testing and is never compiled or loaded by USMP.
 */
public final class CodexLabelReviewFindingRegression {
    private final String key;

    public CodexLabelReviewFindingRegression(String key) {
        this.key = Objects.requireNonNull(key, "key");
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof CodexLabelReviewFindingRegression that)) {
            return false;
        }
        return key.equals(that.key);
    }
}
