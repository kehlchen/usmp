package dev.kehlchen.ultimatesmp.core.module;

/**
 * Thrown when a module cannot be registered (for example, duplicate module ID or invalid state).
 */
public final class ModuleRegistrationException extends RuntimeException {
    public ModuleRegistrationException(String message) {
        super(message);
    }

    public ModuleRegistrationException(String message, Throwable cause) {
        super(message, cause);
    }
}
