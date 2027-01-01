package dev.kehlchen.ultimatesmp.core.permission;

import java.util.regex.Pattern;

/**
 * Validates permission names owned by Ultimate SMP.
 *
 * <p>Permission names must start with {@code ultimatesmp.} and contain at least one
 * dot-separated node. Each node must be 1-64 lowercase ASCII characters, start with
 * {@code a-z}, and may continue with {@code a-z}, {@code 0-9}, {@code _}, or {@code -}.
 * Wildcards and silent normalization are deliberately not supported.
 *
 * <p>This class validates names only. It does not register permissions, grant access,
 * or decide whether a caller is authorized to perform an operation.
 */
public final class PermissionNameValidator {
    private static final Pattern VALID_PATTERN =
            Pattern.compile("^ultimatesmp\\.[a-z][a-z0-9_-]{0,63}(?:\\.[a-z][a-z0-9_-]{0,63})*$");

    private PermissionNameValidator() {
        // Utility class.
    }

    /**
     * Returns whether {@code permission} follows the Ultimate SMP permission namespace.
     *
     * @param permission candidate permission name
     * @return {@code true} when the name is valid; {@code false} for {@code null} or invalid names
     */
    public static boolean isValid(String permission) {
        return permission != null && VALID_PATTERN.matcher(permission).matches();
    }

    /**
     * Returns the supplied permission name or rejects it when it is invalid.
     *
     * @param permission candidate permission name
     * @return the unchanged permission name
     * @throws IllegalArgumentException when the name is null or does not follow the namespace
     */
    public static String requireValid(String permission) {
        if (!isValid(permission)) {
            throw new IllegalArgumentException(
                    "Invalid permission name: expected a lowercase dot-separated name under 'ultimatesmp.'.");
        }
        return permission;
    }
}
