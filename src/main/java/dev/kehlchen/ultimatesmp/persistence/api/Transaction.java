package dev.kehlchen.ultimatesmp.persistence.api;

/**
 * Opaque handle for one running transaction. Domain code only passes it to repositories. It is
 * confined to its worker thread and unusable once the work returns.
 */
public interface Transaction {
    boolean isReadOnly();
}
