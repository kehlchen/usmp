package dev.kehlchen.ultimatesmp.api.service;

/**
 * Thrown when a required service is not registered or has been removed because its owner
 * was disabled or unloaded.
 */
public final class ServiceNotFoundException extends RuntimeException {
    public ServiceNotFoundException(String message) {
        super(message);
    }
}
