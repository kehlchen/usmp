package dev.kehlchen.ultimatesmp.core.time;

import java.time.Instant;
import java.util.Objects;

/**
 * Converts UTC instants to and from the epoch-millisecond representation used by persistence.
 *
 * <p>{@link Instant} is always an absolute point on the UTC timeline. No server-local timezone
 * or daylight-saving rules are involved in this conversion.</p>
 */
public final class UtcTimestampCodec {

    private UtcTimestampCodec() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Encodes an instant as milliseconds from the UTC epoch.
     *
     * @param instant the instant to encode
     * @return the number of milliseconds since 1970-01-01T00:00:00Z
     * @throws NullPointerException if {@code instant} is null
     * @throws ArithmeticException if the instant cannot be represented as epoch milliseconds
     */
    public static long toEpochMillis(Instant instant) {
        return Objects.requireNonNull(instant, "instant must not be null").toEpochMilli();
    }

    /**
     * Decodes milliseconds from the UTC epoch into an instant.
     *
     * @param epochMillis milliseconds since 1970-01-01T00:00:00Z
     * @return the corresponding UTC instant
     */
    public static Instant fromEpochMillis(long epochMillis) {
        return Instant.ofEpochMilli(epochMillis);
    }
}
