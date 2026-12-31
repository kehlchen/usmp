package dev.kehlchen.ultimatesmp.api.event;

import java.time.Instant;

/**
 * Marker contract for immutable domain events exchanged between modules.
 *
 * <p>Implementations must be immutable and must not expose mutable collections or references to
 * Bukkit/Paper objects. Java records are recommended, with defensive copies of any mutable
 * values in their compact constructors. Every event carries the UTC instant at which the
 * represented domain transition occurred.
 */
public interface DomainEvent {
    /**
     * Returns the UTC instant at which the represented domain transition occurred.
     */
    Instant occurredAt();
}
