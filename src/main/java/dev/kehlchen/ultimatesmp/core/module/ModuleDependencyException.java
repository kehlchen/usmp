package dev.kehlchen.ultimatesmp.core.module;

/**
 * Thrown when module dependency declarations are missing, cyclic, or unsatisfied for an operation.
 */
public final class ModuleDependencyException extends RuntimeException {
    public ModuleDependencyException(String message) {
        super(message);
    }

    public ModuleDependencyException(String message, Throwable cause) {
        super(message, cause);
    }
}
