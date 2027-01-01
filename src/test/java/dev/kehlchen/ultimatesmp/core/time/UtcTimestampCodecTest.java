package dev.kehlchen.ultimatesmp.core.time;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class UtcTimestampCodecTest {

    @Test
    void roundTripsEpochAndPositiveAndNegativeTimestamps() {
        Instant[] instants = {
                Instant.EPOCH,
                Instant.ofEpochMilli(1L),
                Instant.ofEpochMilli(-1L),
                Instant.parse("2026-07-01T12:34:56.789Z"),
                Instant.parse("1969-12-31T23:59:59.999Z")
        };

        for (Instant instant : instants) {
            assertEquals(instant, UtcTimestampCodec.fromEpochMillis(
                    UtcTimestampCodec.toEpochMillis(instant)));
        }
    }

    @Test
    void roundTripsTheFullEpochMillisecondLongRange() {
        assertEquals(Instant.ofEpochMilli(Long.MIN_VALUE),
                UtcTimestampCodec.fromEpochMillis(
                        UtcTimestampCodec.toEpochMillis(Instant.ofEpochMilli(Long.MIN_VALUE))));
        assertEquals(Instant.ofEpochMilli(Long.MAX_VALUE),
                UtcTimestampCodec.fromEpochMillis(
                        UtcTimestampCodec.toEpochMillis(Instant.ofEpochMilli(Long.MAX_VALUE))));
    }

    @Test
    void normalizesOffsetInputToTheSameUtcInstant() {
        Instant offsetInstant = Instant.parse("2026-07-01T14:34:56.789+02:00");
        Instant utcInstant = Instant.parse("2026-07-01T12:34:56.789Z");

        assertEquals(UtcTimestampCodec.toEpochMillis(utcInstant),
                UtcTimestampCodec.toEpochMillis(offsetInstant));
    }

    @Test
    void rejectsNullInstant() {
        assertThrows(NullPointerException.class, () -> UtcTimestampCodec.toEpochMillis(null));
    }

    @Test
    void rejectsInstantsOutsideEpochMillisecondRange() {
        assertThrows(ArithmeticException.class,
                () -> UtcTimestampCodec.toEpochMillis(Instant.MAX));
        assertThrows(ArithmeticException.class,
                () -> UtcTimestampCodec.toEpochMillis(Instant.MIN));
    }
}
