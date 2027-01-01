package dev.kehlchen.ultimatesmp.core.permission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

class PermissionNameValidatorTest {
    @ParameterizedTest
    @ValueSource(strings = {
            "ultimatesmp.a",
            "ultimatesmp.admin",
            "ultimatesmp.goal.create",
            "ultimatesmp.pvp.toggle",
            "ultimatesmp.web_dashboard.read",
            "ultimatesmp.my-module.action-1"
    })
    void acceptsValidPermissionNames(String permission) {
        assertTrue(PermissionNameValidator.isValid(permission));
        assertEquals(permission, PermissionNameValidator.requireValid(permission));
    }

    @Test
    void rejectsNull() {
        assertFalse(PermissionNameValidator.isValid(null));
        assertThrows(IllegalArgumentException.class, () -> PermissionNameValidator.requireValid(null));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "ultimatesmp",
            "ultimatesmp.",
            "minecraft.admin",
            "UltimateSMP.admin",
            "ultimatesmp.Admin",
            "ultimatesmp..admin",
            ".ultimatesmp.admin",
            "ultimatesmp.admin.",
            "ultimatesmp.1admin",
            "ultimatesmp._admin",
            "ultimatesmp.-admin",
            "ultimatesmp.admin.create user",
            "ultimatesmp.admin:create",
            "ultimatesmp.admin/create",
            "ultimatesmp.admin.*",
            "ultimatesmp.*",
            " ultimatesmp.admin",
            "ultimatesmp.admin "
    })
    void rejectsNamesOutsideTheNamespaceOrGrammar(String permission) {
        assertFalse(PermissionNameValidator.isValid(permission));
        assertThrows(IllegalArgumentException.class, () -> PermissionNameValidator.requireValid(permission));
    }

    @Test
    void acceptsNodeAtMaximumLength() {
        String maximumNode = "a".repeat(64);

        assertTrue(PermissionNameValidator.isValid("ultimatesmp." + maximumNode));
    }

    @Test
    void rejectsNodeLongerThanMaximumLength() {
        String overlongNode = "a".repeat(65);

        assertFalse(PermissionNameValidator.isValid("ultimatesmp." + overlongNode));
    }
}
