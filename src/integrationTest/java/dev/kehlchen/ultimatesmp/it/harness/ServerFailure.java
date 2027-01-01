package dev.kehlchen.ultimatesmp.it.harness;

import java.util.List;

/** A server lifecycle failure whose message carries the most recent log lines. */
public final class ServerFailure extends AssertionError {
    private static final long serialVersionUID = 1L;
    private static final int EXCERPT_LINES = 40;

    public ServerFailure(String reason, List<String> log) {
        super(reason + System.lineSeparator() + excerpt(log));
    }

    private static String excerpt(List<String> log) {
        int from = Math.max(0, log.size() - EXCERPT_LINES);
        return "--- last " + (log.size() - from) + " of " + log.size() + " log lines ---"
                + System.lineSeparator() + String.join(System.lineSeparator(), log.subList(from, log.size()));
    }
}
