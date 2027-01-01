package dev.kehlchen.ultimatesmp.it.harness;

import java.util.List;

/** Pure functions over captured log lines; the tests decide what to assert. */
public final class LogInspector {
    private LogInspector() {
    }

    public static long count(List<String> log, String fragment) {
        return log.stream().filter(line -> line.contains(fragment)).count();
    }

    public static List<String> unexpectedErrors(List<String> log, HarnessConfig config) {
        return log.stream()
                .filter(line -> config.errorPattern().matcher(line).find())
                .filter(line -> config.ignoreErrorPattern() == null
                        || !config.ignoreErrorPattern().matcher(line).find())
                .toList();
    }
}
