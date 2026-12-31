package dev.kehlchen.ultimatesmp.core.module;

/**
 * Thrown when a module fails during a lifecycle transition or violates lifecycle rules.
 */
public final class ModuleLifecycleException extends RuntimeException {
    public ModuleLifecycleException(String message) {
        super(message);
    }

    public ModuleLifecycleException(String message, Throwable cause) {
        super(message, cause);
    }
}
