package dev.kehlchen.ultimatesmp.persistence.connection;

/** Invalid storage configuration; the message names the key and never contains secrets. */
public final class StorageConfigException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public StorageConfigException(String message) {
        super(message);
    }
}
