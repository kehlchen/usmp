package dev.kehlchen.ultimatesmp.core.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.ultimatesmp.api.module.ModuleId;
import dev.kehlchen.ultimatesmp.api.service.ServiceNotFoundException;
import dev.kehlchen.ultimatesmp.api.service.ServiceRegistration;
import dev.kehlchen.ultimatesmp.api.service.ServiceRegistrationException;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class DefaultServiceRegistryTest {
    private static final ModuleId OWNER_A = ModuleId.of("owner-a");
    private static final ModuleId OWNER_B = ModuleId.of("owner-b");

    private interface GreetingService {
        String greeting();
    }

    private interface OtherService {
    }

    private interface ThirdService {
    }

    private record Greeting(String greeting) implements GreetingService {
    }

    private record Other() implements OtherService {
    }

    private record Third() implements ThirdService {
    }

    @Test
    void registersAndLooksUpServiceByExactType() {
        DefaultServiceRegistry registry = new DefaultServiceRegistry();
        GreetingService greeting = new Greeting("hello");

        ServiceRegistration registration = registry.register(OWNER_A, GreetingService.class, greeting);

        assertEquals(OWNER_A, registration.owner());
        assertEquals(GreetingService.class, registration.serviceType());
        assertTrue(registration.isActive());
        assertTrue(registry.isRegistered(GreetingService.class));
        assertEquals(Optional.of(greeting), registry.find(GreetingService.class));
        assertSame(greeting, registry.require(GreetingService.class));
        assertFalse(registry.isRegistered(OtherService.class));
        assertTrue(registry.find(OtherService.class).isEmpty());
    }

    @Test
    void rejectsDuplicateRegistrationWithoutReplacingExistingService() {
        DefaultServiceRegistry registry = new DefaultServiceRegistry();
        GreetingService first = new Greeting("first");
        GreetingService second = new Greeting("second");
        registry.register(OWNER_A, GreetingService.class, first);

        ServiceRegistrationException sameOwner = assertThrows(
                ServiceRegistrationException.class,
                () -> registry.register(OWNER_A, GreetingService.class, second));
        assertTrue(sameOwner.getMessage().contains("already registered"));
        assertTrue(sameOwner.getMessage().contains("owner-a"));

        ServiceRegistrationException otherOwner = assertThrows(
                ServiceRegistrationException.class,
                () -> registry.register(OWNER_B, GreetingService.class, second));
        assertTrue(otherOwner.getMessage().contains("already registered"));
        assertSame(first, registry.require(GreetingService.class));
    }

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void rejectsInvalidRegistrationArgumentsAndMismatchedInstances() {
        DefaultServiceRegistry registry = new DefaultServiceRegistry();
        GreetingService greeting = new Greeting("hello");

        assertThrows(NullPointerException.class, () -> registry.register(null, GreetingService.class, greeting));
        assertThrows(NullPointerException.class, () -> registry.register(OWNER_A, null, greeting));
        assertThrows(NullPointerException.class, () -> registry.register(OWNER_A, GreetingService.class, null));
        assertThrows(
                ServiceRegistrationException.class,
                () -> registry.register(OWNER_A, (Class) OtherService.class, greeting));
        assertFalse(registry.isRegistered(GreetingService.class));
    }

    @Test
    void missingServiceLookupHasClearFailureBehavior() {
        DefaultServiceRegistry registry = new DefaultServiceRegistry();

        assertTrue(registry.find(GreetingService.class).isEmpty());
        ServiceNotFoundException ex = assertThrows(
                ServiceNotFoundException.class,
                () -> registry.require(GreetingService.class));
        assertTrue(ex.getMessage().contains(GreetingService.class.getName()));
        assertFalse(registry.unregister(OWNER_A, GreetingService.class));
    }

    @Test
    void explicitRemovalHonorsOwnershipAndHandlesAreIdempotent() {
        DefaultServiceRegistry registry = new DefaultServiceRegistry();
        GreetingService greeting = new Greeting("hello");
        ServiceRegistration registration = registry.register(OWNER_A, GreetingService.class, greeting);

        assertThrows(
                ServiceRegistrationException.class,
                () -> registry.unregister(OWNER_B, GreetingService.class));
        assertSame(greeting, registry.require(GreetingService.class));

        registration.close();
        registration.close();
        assertFalse(registration.isActive());
        assertFalse(registry.isRegistered(GreetingService.class));
        assertTrue(registry.find(GreetingService.class).isEmpty());

        ServiceRegistration second = registry.register(OWNER_B, GreetingService.class, greeting);
        assertTrue(registry.unregister(OWNER_B, GreetingService.class));
        assertFalse(second.isActive());
        assertFalse(registry.unregister(OWNER_B, GreetingService.class));
    }

    @Test
    void staleHandleDoesNotRemoveNewerRegistrationForSameType() {
        DefaultServiceRegistry registry = new DefaultServiceRegistry();
        ServiceRegistration first = registry.register(OWNER_A, GreetingService.class, new Greeting("first"));
        first.close();

        GreetingService replacement = new Greeting("replacement");
        registry.register(OWNER_B, GreetingService.class, replacement);
        first.close();

        assertSame(replacement, registry.require(GreetingService.class));
    }

    @Test
    void removeAllOwnedByOnlyRemovesMatchingOwnerServices() {
        DefaultServiceRegistry registry = new DefaultServiceRegistry();
        GreetingService ownerAGreeting = new Greeting("a");
        OtherService ownerAOther = new Other();
        ThirdService ownerBThird = new Third();

        ServiceRegistration first = registry.register(OWNER_A, GreetingService.class, ownerAGreeting);
        ServiceRegistration second = registry.register(OWNER_A, OtherService.class, ownerAOther);
        ServiceRegistration third = registry.register(OWNER_B, ThirdService.class, ownerBThird);

        assertEquals(2, registry.removeAllOwnedBy(OWNER_A));
        assertTrue(registry.isRegistered(ThirdService.class));
        assertSame(ownerBThird, registry.require(ThirdService.class));
        assertFalse(registry.isRegistered(GreetingService.class));
        assertFalse(registry.isRegistered(OtherService.class));
        assertFalse(first.isActive());
        assertFalse(second.isActive());
        assertTrue(third.isActive());
        assertEquals(0, registry.removeAllOwnedBy(OWNER_A));
    }
}
