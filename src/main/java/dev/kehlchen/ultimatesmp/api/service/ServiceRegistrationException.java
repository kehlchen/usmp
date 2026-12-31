package dev.kehlchen.ultimatesmp.api.service;

/**
 * Thrown when a service registration, removal, or ownership operation is invalid.
 */
public final class ServiceRegistrationException extends RuntimeException {
    public ServiceRegistrationException(String message) {
        super(message);
    }
}
