package dev.kehlchen.ultimatesmp.core.service;

import dev.kehlchen.ultimatesmp.api.module.ModuleId;
import dev.kehlchen.ultimatesmp.api.service.ServiceNotFoundException;
import dev.kehlchen.ultimatesmp.api.service.ServiceRegistration;
import dev.kehlchen.ultimatesmp.api.service.ServiceRegistrationException;
import dev.kehlchen.ultimatesmp.core.runtime.ReentrancyGuard;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Thread-safe, owner-aware service registry keyed by exact service type.
 *
 * <p>All operations are synchronous and protected by a single {@link ReentrantLock}. No user
 * callbacks are executed while holding the lock. Mutation operations are rejected while the
 * current thread is dispatching a domain event so listeners cannot change service visibility
 * mid-dispatch.
 *
 * <p>Only one service may be registered per exact type at a time. Registration returns an
 * idempotent handle; removal by explicit type requires matching ownership.
 */
public final class DefaultServiceRegistry implements ModuleServiceRegistry {
    private final ReentrancyGuard guard;
    private final ReentrantLock lock = new ReentrantLock();
    private final Map<Class<?>, Binding<?>> bindings = new LinkedHashMap<>();

    public DefaultServiceRegistry() {
        this(new ReentrancyGuard());
    }

    public DefaultServiceRegistry(ReentrancyGuard guard) {
        this.guard = Objects.requireNonNull(guard, "guard must not be null");
    }

    @Override
    public <T> ServiceRegistration register(ModuleId owner, Class<T> serviceType, T service) {
        Objects.requireNonNull(owner, "owner must not be null");
        Objects.requireNonNull(serviceType, "serviceType must not be null");
        Objects.requireNonNull(service, "service must not be null");
        if (!serviceType.isInstance(service)) {
            throw new ServiceRegistrationException(
                    "Service instance of type '" + service.getClass().getName()
                            + "' is not assignable to registered type '" + serviceType.getName() + "'");
        }

        lock.lock();
        try {
            guard.ensureNotDispatching("service registration");
            Binding<?> existing = bindings.get(serviceType);
            if (existing != null) {
                throw new ServiceRegistrationException(
                        "Service type '" + serviceType.getName() + "' is already registered by module '"
                                + existing.owner + "'");
            }
            Binding<T> binding = new Binding<>(owner, serviceType, service);
            bindings.put(serviceType, binding);
            return binding;
        } finally {
            lock.unlock();
        }
    }

    @Override
    public <T> Optional<T> find(Class<T> serviceType) {
        Objects.requireNonNull(serviceType, "serviceType must not be null");
        lock.lock();
        try {
            Binding<?> binding = bindings.get(serviceType);
            if (binding == null) {
                return Optional.empty();
            }
            return Optional.of(serviceType.cast(binding.service));
        } finally {
            lock.unlock();
        }
    }

    @Override
    public <T> T require(Class<T> serviceType) {
        Objects.requireNonNull(serviceType, "serviceType must not be null");
        return find(serviceType).orElseThrow(() -> new ServiceNotFoundException(
                "No service is registered for type '" + serviceType.getName() + "'"));
    }

    @Override
    public <T> boolean isRegistered(Class<T> serviceType) {
        Objects.requireNonNull(serviceType, "serviceType must not be null");
        lock.lock();
        try {
            return bindings.containsKey(serviceType);
        } finally {
            lock.unlock();
        }
    }

    @Override
    public <T> boolean unregister(ModuleId owner, Class<T> serviceType) {
        Objects.requireNonNull(owner, "owner must not be null");
        Objects.requireNonNull(serviceType, "serviceType must not be null");
        lock.lock();
        try {
            guard.ensureNotDispatching("service unregistration");
            Binding<?> existing = bindings.get(serviceType);
            if (existing == null) {
                return false;
            }
            if (!existing.owner.equals(owner)) {
                throw new ServiceRegistrationException(
                        "Service type '" + serviceType.getName() + "' is owned by module '"
                                + existing.owner + "', not '" + owner + "'");
            }
            existing.active = false;
            bindings.remove(serviceType);
            return true;
        } finally {
            lock.unlock();
        }
    }

    @Override
    public int removeAllOwnedBy(ModuleId owner) {
        Objects.requireNonNull(owner, "owner must not be null");
        lock.lock();
        try {
            guard.ensureNotDispatching("service unregistration");
            int removed = 0;
            Iterator<Map.Entry<Class<?>, Binding<?>>> iterator = bindings.entrySet().iterator();
            while (iterator.hasNext()) {
                Binding<?> binding = iterator.next().getValue();
                if (binding.owner.equals(owner)) {
                    binding.active = false;
                    iterator.remove();
                    removed++;
                }
            }
            return removed;
        } finally {
            lock.unlock();
        }
    }

    private void closeBinding(Binding<?> binding) {
        lock.lock();
        try {
            if (!binding.active) {
                return;
            }
            guard.ensureNotDispatching("service unregistration");
            binding.active = false;
            if (bindings.get(binding.serviceType) == binding) {
                bindings.remove(binding.serviceType);
            }
        } finally {
            lock.unlock();
        }
    }

    private final class Binding<T> implements ServiceRegistration {
        private final ModuleId owner;
        private final Class<T> serviceType;
        private final T service;
        private volatile boolean active = true;

        private Binding(ModuleId owner, Class<T> serviceType, T service) {
            this.owner = owner;
            this.serviceType = serviceType;
            this.service = service;
        }

        @Override
        public ModuleId owner() {
            return owner;
        }

        @Override
        public Class<?> serviceType() {
            return serviceType;
        }

        @Override
        public boolean isActive() {
            lock.lock();
            try {
                return active;
            } finally {
                lock.unlock();
            }
        }

        @Override
        public void close() {
            closeBinding(this);
        }
    }
}
