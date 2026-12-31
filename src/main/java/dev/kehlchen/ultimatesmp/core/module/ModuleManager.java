package dev.kehlchen.ultimatesmp.core.module;

import dev.kehlchen.ultimatesmp.api.event.DispatchResult;
import dev.kehlchen.ultimatesmp.api.event.DomainEvent;
import dev.kehlchen.ultimatesmp.api.event.EventDispatcher;
import dev.kehlchen.ultimatesmp.api.event.EventHandler;
import dev.kehlchen.ultimatesmp.api.event.EventPublisher;
import dev.kehlchen.ultimatesmp.api.event.EventSubscription;
import dev.kehlchen.ultimatesmp.api.event.ReentrantOperationException;
import dev.kehlchen.ultimatesmp.api.module.ModuleContext;
import dev.kehlchen.ultimatesmp.api.module.ModuleDependency;
import dev.kehlchen.ultimatesmp.api.module.ModuleDescriptor;
import dev.kehlchen.ultimatesmp.api.module.ModuleDiagnostic;
import dev.kehlchen.ultimatesmp.api.module.ModuleId;
import dev.kehlchen.ultimatesmp.api.module.ModuleState;
import dev.kehlchen.ultimatesmp.api.module.PluginModule;
import dev.kehlchen.ultimatesmp.api.service.ServiceRegistration;
import dev.kehlchen.ultimatesmp.core.event.DefaultEventDispatcher;
import dev.kehlchen.ultimatesmp.core.runtime.ReentrancyGuard;
import dev.kehlchen.ultimatesmp.core.service.DefaultServiceRegistry;
import dev.kehlchen.ultimatesmp.core.service.ModuleServiceRegistry;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Coordinates registration, dependency validation, deterministic initialization,
 * rollback on failure, diagnostics, and idempotent shutdown of runtime modules.
 */
public final class ModuleManager {
    private final Logger logger;
    private final Clock clock;
    private final ModuleServiceRegistry serviceRegistry;
    private final EventDispatcher eventDispatcher;
    /** Serializes state-changing operations while allowing read-only state queries during callbacks. */
    private final ReentrantLock lifecycleTransitionLock = new ReentrantLock();
    private final ReentrantLock lock = new ReentrantLock();
    private final Map<ModuleId, ManagedModule> modules = new LinkedHashMap<>();
    private List<ModuleId> lastStartupOrder = List.of();
    private boolean lifecycleCallbackActive;

    public ModuleManager(Logger logger) {
        this(logger, Clock.systemUTC());
    }

    public ModuleManager(Logger logger, Clock clock) {
        this(logger, clock, new ReentrancyGuard());
    }

    private ModuleManager(Logger logger, Clock clock, ReentrancyGuard guard) {
        this(
                logger,
                clock,
                new DefaultServiceRegistry(Objects.requireNonNull(guard, "guard must not be null")),
                new DefaultEventDispatcher(logger, guard));
    }

    public ModuleManager(
            Logger logger,
            Clock clock,
            ModuleServiceRegistry serviceRegistry,
            EventDispatcher eventDispatcher
    ) {
        this.logger = Objects.requireNonNull(logger, "logger must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
        this.serviceRegistry = Objects.requireNonNull(serviceRegistry, "serviceRegistry must not be null");
        this.eventDispatcher = Objects.requireNonNull(eventDispatcher, "eventDispatcher must not be null");
    }

    /**
     * Registers a module before activation.
     *
     * @throws ModuleRegistrationException if the module ID is already registered
     */
    public void register(PluginModule module) {
        Objects.requireNonNull(module, "module must not be null");
        ModuleDescriptor descriptor = Objects.requireNonNull(
                module.descriptor(), "module.descriptor() must not be null");

        ensureNotDispatching("register");
        lifecycleTransitionLock.lock();
        lock.lock();
        try {
            ensureNotInLifecycleCallback("register");
            ModuleId id = descriptor.id();
            if (modules.containsKey(id)) {
                throw new ModuleRegistrationException("Duplicate module ID '" + id + "'");
            }
            modules.put(id, new ManagedModule(module, descriptor, modules.size(), clock.instant()));
        } finally {
            lock.unlock();
            lifecycleTransitionLock.unlock();
        }
    }

    /**
     * Validates all module dependencies and returns the deterministic topological startup order.
     *
     * @throws ModuleDependencyException if a required dependency is missing or a cycle exists
     */
    public List<ModuleId> validateDependencies() {
        lock.lock();
        try {
            return resolveStartupOrder();
        } finally {
            lock.unlock();
        }
    }

    /**
     * Validates all dependencies upfront and executes {@code onLoad} then {@code onEnable}
     * in deterministic dependency order.
     *
     * <p>If dependency validation fails, no module is loaded or enabled. If an individual
     * module fails during load or enable, its partial resources are rolled back, its state
     * becomes {@link ModuleState#FAILED}, and modules requiring it are not enabled.
     *
     * @throws ModuleDependencyException if upfront dependency validation fails
     */
    public ModuleStartupResult startAll() {
        ensureNotDispatching("startAll");
        lifecycleTransitionLock.lock();
        lock.lock();
        try {
            ensureNotInLifecycleCallback("startAll");
            List<ModuleId> order = resolveStartupOrder();
            this.lastStartupOrder = order;

            Map<ModuleId, String> failed = new LinkedHashMap<>();
            List<ModuleId> enabled = new ArrayList<>();

            for (ModuleId id : order) {
                ManagedModule managed = modules.get(id);
                if (managed.state == ModuleState.UNLOADED) {
                    String msg = "Module '" + id + "' is unloaded and cannot be started";
                    managed.markFailed(msg, clock.instant());
                    failed.put(id, msg);
                    continue;
                }
                if (managed.loaded) {
                    continue;
                }

                String failedDep = findUnreadyRequiredDependency(managed, false);
                if (failedDep != null) {
                    String msg = "Cannot load module '" + id + "': " + failedDep;
                    managed.markFailed(msg, clock.instant());
                    failed.put(id, msg);
                    logger.severe(msg);
                    continue;
                }

                try {
                    loadSingle(managed);
                } catch (Exception ex) {
                    String msg = formatError("Load failed for module '" + id + "'", ex);
                    failed.put(id, msg);
                }
            }

            for (ModuleId id : order) {
                ManagedModule managed = modules.get(id);
                if (managed.state == ModuleState.ENABLED) {
                    enabled.add(id);
                    continue;
                }
                if (managed.state == ModuleState.FAILED) {
                    failed.putIfAbsent(id, managed.lastError != null ? managed.lastError : "Module failed during load");
                    continue;
                }
                if (managed.state == ModuleState.UNLOADED) {
                    continue;
                }

                String unreadyDep = findUnreadyRequiredDependency(managed, true);
                if (unreadyDep != null) {
                    String msg = "Cannot enable module '" + id + "': " + unreadyDep;
                    managed.markFailed(msg, clock.instant());
                    failed.put(id, msg);
                    logger.severe(msg);
                    continue;
                }

                try {
                    enableSingle(managed);
                    enabled.add(id);
                } catch (Exception ex) {
                    String msg = formatError("Enable failed for module '" + id + "'", ex);
                    failed.put(id, msg);
                }
            }

            return new ModuleStartupResult(order, enabled, failed);
        } finally {
            lock.unlock();
            lifecycleTransitionLock.unlock();
        }
    }

    /**
     * Enables a single registered module (loading it first if needed) after verifying that
     * all required dependencies are currently {@link ModuleState#ENABLED}.
     */
    public void enableModule(ModuleId id) {
        Objects.requireNonNull(id, "id must not be null");
        ensureNotDispatching("enableModule");
        lifecycleTransitionLock.lock();
        lock.lock();
        try {
            ensureNotInLifecycleCallback("enableModule");
            ManagedModule managed = requireModule(id);
            if (managed.state == ModuleState.ENABLED) {
                return;
            }
            if (managed.state == ModuleState.UNLOADED) {
                throw new ModuleLifecycleException("Module '" + id + "' has been unloaded and cannot be enabled");
            }

            String unreadyDep = findUnreadyRequiredDependency(managed, true);
            if (unreadyDep != null) {
                throw new ModuleDependencyException("Cannot enable module '" + id + "': " + unreadyDep);
            }

            if (!managed.loaded) {
                try {
                    loadSingle(managed);
                } catch (Exception ex) {
                    throw new ModuleLifecycleException(
                            formatError("Failed to load module '" + id + "'", ex), ex);
                }
            }

            try {
                enableSingle(managed);
            } catch (Exception ex) {
                throw new ModuleLifecycleException(
                        formatError("Failed to enable module '" + id + "'", ex), ex);
            }
        } finally {
            lock.unlock();
            lifecycleTransitionLock.unlock();
        }
    }

    /**
     * Idempotently disables a single enabled module and cleans up its enable-phase resources.
     *
     * @throws ModuleDependencyException if another currently enabled module requires {@code id}
     * @throws ModuleLifecycleException if {@code onDisable} or resource cleanup throws
     */
    public void disableModule(ModuleId id) {
        Objects.requireNonNull(id, "id must not be null");
        ensureNotDispatching("disableModule");
        lifecycleTransitionLock.lock();
        lock.lock();
        try {
            ensureNotInLifecycleCallback("disableModule");
            ManagedModule managed = requireModule(id);
            if (managed.state != ModuleState.ENABLED) {
                return;
            }

            List<ModuleId> activeDependents = findEnabledRequiredDependents(id);
            if (!activeDependents.isEmpty()) {
                throw new ModuleDependencyException(
                        "Cannot disable module '" + id + "' while enabled dependents require it: " + activeDependents);
            }

            Exception failure = disableSingle(managed);
            if (failure != null) {
                throw new ModuleLifecycleException(
                        formatError("Failed to disable module '" + id + "' cleanly", failure), failure);
            }
        } finally {
            lock.unlock();
            lifecycleTransitionLock.unlock();
        }
    }

    /**
     * Safely disables all enabled modules and unloads all loaded modules in reverse dependency order.
     *
     * <p>Errors from individual modules or cleanup hooks are logged and recorded in the returned
     * {@link ModuleShutdownResult} without aborting shutdown of remaining modules.
     */
    public ModuleShutdownResult shutdownAll() {
        ensureNotDispatching("shutdownAll");
        lifecycleTransitionLock.lock();
        lock.lock();
        try {
            ensureNotInLifecycleCallback("shutdownAll");
            List<ModuleId> shutdownOrder = resolveShutdownOrder();
            List<ModuleId> disabled = new ArrayList<>();
            List<ModuleId> unloaded = new ArrayList<>();
            Map<ModuleId, String> failed = new LinkedHashMap<>();

            for (ModuleId id : shutdownOrder) {
                ManagedModule managed = modules.get(id);
                if (managed.state == ModuleState.ENABLED) {
                    Exception failure = disableSingle(managed);
                    if (failure != null) {
                        failed.put(id, formatError("Disable failed for module '" + id + "'", failure));
                    } else {
                        disabled.add(id);
                    }
                }
            }

            for (ModuleId id : shutdownOrder) {
                ManagedModule managed = modules.get(id);
                if (managed.state != ModuleState.UNLOADED) {
                    Exception failure = unloadSingle(managed);
                    if (failure != null) {
                        failed.putIfAbsent(id, formatError("Unload failed for module '" + id + "'", failure));
                    } else {
                        unloaded.add(id);
                    }
                }
            }

            return new ModuleShutdownResult(disabled, unloaded, failed);
        } finally {
            lock.unlock();
            lifecycleTransitionLock.unlock();
        }
    }

    /**
     * Returns whether the given module is currently registered and {@link ModuleState#ENABLED}.
     */
    public boolean isModuleEnabled(ModuleId id) {
        Objects.requireNonNull(id, "id must not be null");
        lock.lock();
        try {
            ManagedModule managed = modules.get(id);
            return managed != null && managed.state == ModuleState.ENABLED;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Returns the current state of {@code id}, if registered.
     */
    public Optional<ModuleState> getModuleState(ModuleId id) {
        Objects.requireNonNull(id, "id must not be null");
        lock.lock();
        try {
            ManagedModule managed = modules.get(id);
            return managed != null ? Optional.of(managed.state) : Optional.empty();
        } finally {
            lock.unlock();
        }
    }

    /**
     * Returns an immutable diagnostic snapshot of all registered modules in registration order.
     */
    public List<ModuleDiagnostic> diagnostics() {
        lock.lock();
        try {
            List<ModuleDiagnostic> result = new ArrayList<>(modules.size());
            for (ManagedModule managed : modules.values()) {
                result.add(new ModuleDiagnostic(
                        managed.descriptor.id(),
                        managed.descriptor.displayName(),
                        managed.descriptor.version(),
                        managed.state,
                        managed.descriptor.dependencies(),
                        managed.loadCleanups.size() + managed.enableCleanups.size(),
                        managed.lastError,
                        managed.lastTransitionAt));
            }
            return List.copyOf(result);
        } finally {
            lock.unlock();
        }
    }

    private void loadSingle(ManagedModule managed) throws Exception {
        ModuleId id = managed.descriptor.id();
        ScopedModuleContext context = new ScopedModuleContext(
                managed.descriptor, managed.loadCleanups, LifecyclePhase.LOAD);
        boolean succeeded = false;
        lifecycleCallbackActive = true;
        try {
            invokeLifecycleCallback(context, () -> managed.module.onLoad(context));
            succeeded = true;
            managed.loaded = true;
            managed.markTransition(ModuleState.LOADED, null, clock.instant());
            logger.info("Loaded module '" + id + "' v" + managed.descriptor.version());
        } catch (Exception ex) {
            String message = formatError("Load failed for module '" + id + "'", ex);
            logger.log(Level.SEVERE, message, ex);
            managed.markFailed(message, clock.instant());
            throw ex;
        } finally {
            try {
                if (!succeeded) {
                    removeOwnedRegistrations(id);
                    closeCleanupsUnlocked(id, managed.loadCleanups);
                    removeOwnedRegistrations(id);
                }
            } finally {
                lifecycleCallbackActive = false;
            }
        }
    }

    private void enableSingle(ManagedModule managed) throws Exception {
        ModuleId id = managed.descriptor.id();
        RuntimeEventPublisher runtimePublisher = new RuntimeEventPublisher(eventDispatcher, id);
        ScopedModuleContext context = new ScopedModuleContext(
                managed.descriptor, managed.enableCleanups, LifecyclePhase.ENABLE, runtimePublisher);
        boolean succeeded = false;
        lifecycleCallbackActive = true;
        try {
            invokeLifecycleCallback(context, () -> managed.module.onEnable(context));
            succeeded = true;
            runtimePublisher.activate();
            managed.runtimePublisher = runtimePublisher;
            managed.markTransition(ModuleState.ENABLED, null, clock.instant());
            logger.info("Enabled module '" + id + "' v" + managed.descriptor.version());
        } catch (Exception ex) {
            String message = formatError("Enable failed for module '" + id + "'", ex);
            logger.log(Level.SEVERE, message, ex);
            managed.markFailed(message, clock.instant());
            throw ex;
        } finally {
            try {
                if (!succeeded) {
                    runtimePublisher.deactivate();
                    removeOwnedRegistrations(id);
                    closeCleanupsUnlocked(id, managed.enableCleanups);
                    removeOwnedRegistrations(id);
                }
            } finally {
                lifecycleCallbackActive = false;
            }
        }
    }

    private Exception disableSingle(ManagedModule managed) {
        ModuleId id = managed.descriptor.id();
        ScopedModuleContext context = new ScopedModuleContext(
                managed.descriptor, null, LifecyclePhase.DISABLE);
        Exception failure = null;
        RuntimeEventPublisher runtimePublisher = managed.runtimePublisher;
        if (runtimePublisher != null) {
            runtimePublisher.deactivate();
        }
        lifecycleCallbackActive = true;
        try {
            try {
                invokeLifecycleCallback(context, () -> managed.module.onDisable(context));
            } catch (Exception ex) {
                failure = ex;
                logger.log(Level.SEVERE, formatError("Error in onDisable for module '" + id + "'", ex), ex);
            } finally {
                // Revoke first: no new invocation may be claimed while resources are closing.
                failure = combineFailures(failure, removeOwnedRegistrations(id));
                Exception cleanupFailure = closeCleanupsUnlocked(id, managed.enableCleanups);
                failure = combineFailures(failure, cleanupFailure);
                // Safety net for registrations a resource created while it was closing.
                Exception registrationFailure = removeOwnedRegistrations(id);
                failure = combineFailures(failure, registrationFailure);
                managed.runtimePublisher = null;
            }
        } finally {
            lifecycleCallbackActive = false;
        }

        if (failure != null) {
            managed.markFailed(formatError("Disable failed for module '" + id + "'", failure), clock.instant());
        } else {
            managed.markTransition(ModuleState.DISABLED, null, clock.instant());
            logger.info("Disabled module '" + id + "'");
        }
        return failure;
    }

    private Exception unloadSingle(ManagedModule managed) {
        ModuleId id = managed.descriptor.id();
        ScopedModuleContext context = new ScopedModuleContext(
                managed.descriptor, null, LifecyclePhase.UNLOAD);
        Exception failure = null;
        if (managed.runtimePublisher != null) {
            managed.runtimePublisher.deactivate();
            managed.runtimePublisher = null;
        }
        lifecycleCallbackActive = true;
        try {
            if (managed.loaded) {
                try {
                    invokeLifecycleCallback(context, () -> managed.module.onUnload(context));
                } catch (Exception ex) {
                    failure = ex;
                    logger.log(Level.SEVERE, formatError("Error in onUnload for module '" + id + "'", ex), ex);
                }
            } else {
                context.deactivate();
            }

            failure = combineFailures(failure, removeOwnedRegistrations(id));
            Exception enableCleanupFailure = closeCleanupsUnlocked(id, managed.enableCleanups);
            failure = combineFailures(failure, enableCleanupFailure);
            Exception loadCleanupFailure = closeCleanupsUnlocked(id, managed.loadCleanups);
            failure = combineFailures(failure, loadCleanupFailure);
            Exception registrationFailure = removeOwnedRegistrations(id);
            failure = combineFailures(failure, registrationFailure);
        } finally {
            lifecycleCallbackActive = false;
        }

        managed.loaded = false;
        String errorText = failure != null ? formatError("Unload failed for module '" + id + "'", failure) : null;
        managed.markTransition(ModuleState.UNLOADED, errorText, clock.instant());
        if (failure == null) {
            logger.info("Unloaded module '" + id + "'");
        }
        return failure;
    }

    /**
     * Closes module resources without holding the manager state lock. A {@code close()} method is
     * module code: it may wait for a worker or an in-flight listener that queries this manager.
     * The caller holds {@code lock} exactly once and {@code lifecycleTransitionLock}, and keeps
     * {@code lifecycleCallbackActive} set, so no other transition can interleave.
     */
    private Exception closeCleanupsUnlocked(ModuleId moduleId, List<AutoCloseable> cleanups) {
        lock.unlock();
        try {
            return closeCleanups(moduleId, cleanups);
        } finally {
            lock.lock();
        }
    }

    private Exception closeCleanups(ModuleId moduleId, List<AutoCloseable> cleanups) {
        List<AutoCloseable> snapshot;
        synchronized (cleanups) {
            if (cleanups.isEmpty()) {
                return null;
            }
            snapshot = new ArrayList<>(cleanups);
            cleanups.clear();
        }
        Exception firstFailure = null;
        for (int i = snapshot.size() - 1; i >= 0; i--) {
            AutoCloseable resource = snapshot.get(i);
            try {
                resource.close();
            } catch (Exception ex) {
                logger.log(
                        Level.SEVERE,
                        formatError("Cleanup failure for module '" + moduleId + "'", ex),
                        ex);
                firstFailure = combineFailures(firstFailure, ex);
            }
        }
        return firstFailure;
    }

    private Exception removeOwnedRegistrations(ModuleId moduleId) {
        Exception failure = null;
        try {
            eventDispatcher.removeAllOwnedBy(moduleId);
        } catch (RuntimeException ex) {
            logger.log(
                    Level.SEVERE,
                    formatError("Event subscription cleanup failure for module '" + moduleId + "'", ex),
                    ex);
            failure = combineFailures(failure, ex);
        }
        try {
            serviceRegistry.removeAllOwnedBy(moduleId);
        } catch (RuntimeException ex) {
            logger.log(
                    Level.SEVERE,
                    formatError("Service cleanup failure for module '" + moduleId + "'", ex),
                    ex);
            failure = combineFailures(failure, ex);
        }
        return failure;
    }

    private static Exception combineFailures(Exception existing, Exception next) {
        if (next == null) {
            return existing;
        }
        if (existing == null) {
            return next;
        }
        existing.addSuppressed(next);
        return existing;
    }

    private List<ModuleId> resolveStartupOrder() {
        if (modules.isEmpty()) {
            return List.of();
        }

        List<String> missingErrors = new ArrayList<>();
        Map<ModuleId, List<ModuleId>> dependencyGraph = new LinkedHashMap<>();
        Map<ModuleId, List<ModuleId>> dependentsGraph = new LinkedHashMap<>();
        Map<ModuleId, Integer> inDegree = new HashMap<>();

        for (ManagedModule managed : modules.values()) {
            ModuleId id = managed.descriptor.id();
            dependencyGraph.put(id, new ArrayList<>());
            dependentsGraph.put(id, new ArrayList<>());
            inDegree.put(id, 0);
        }

        for (ManagedModule managed : modules.values()) {
            ModuleId id = managed.descriptor.id();
            for (ModuleDependency dependency : managed.descriptor.dependencies()) {
                ModuleId target = dependency.moduleId();
                if (!modules.containsKey(target)) {
                    if (dependency.required()) {
                        missingErrors.add("'" + id + "' requires missing module '" + target + "'");
                    }
                    continue;
                }
                dependencyGraph.get(id).add(target);
                dependentsGraph.get(target).add(id);
                inDegree.put(id, inDegree.get(id) + 1);
            }
        }

        if (!missingErrors.isEmpty()) {
            throw new ModuleDependencyException(
                    "Missing required module dependencies: " + String.join("; ", missingErrors));
        }

        detectCycle(dependencyGraph);

        PriorityQueue<ManagedModule> ready = new PriorityQueue<>(
                Comparator.comparingInt(m -> m.registrationIndex));
        for (ManagedModule managed : modules.values()) {
            if (inDegree.get(managed.descriptor.id()) == 0) {
                ready.add(managed);
            }
        }

        List<ModuleId> order = new ArrayList<>(modules.size());
        while (!ready.isEmpty()) {
            ManagedModule current = ready.poll();
            ModuleId currentId = current.descriptor.id();
            order.add(currentId);
            for (ModuleId dependentId : dependentsGraph.get(currentId)) {
                int updated = inDegree.get(dependentId) - 1;
                inDegree.put(dependentId, updated);
                if (updated == 0) {
                    ready.add(modules.get(dependentId));
                }
            }
        }

        if (order.size() != modules.size()) {
            throw new ModuleDependencyException("Unable to compute complete topological startup order");
        }
        return List.copyOf(order);
    }

    private void detectCycle(Map<ModuleId, List<ModuleId>> dependencyGraph) {
        Map<ModuleId, VisitState> visitStates = new HashMap<>(modules.size());
        List<ModuleId> path = new ArrayList<>();

        for (ModuleId id : modules.keySet()) {
            if (visitStates.getOrDefault(id, VisitState.UNVISITED) == VisitState.UNVISITED) {
                dfsDetectCycle(id, dependencyGraph, visitStates, path);
            }
        }
    }

    private void dfsDetectCycle(
            ModuleId current,
            Map<ModuleId, List<ModuleId>> dependencyGraph,
            Map<ModuleId, VisitState> visitStates,
            List<ModuleId> path
    ) {
        visitStates.put(current, VisitState.VISITING);
        path.add(current);

        for (ModuleId dependency : dependencyGraph.get(current)) {
            VisitState state = visitStates.getOrDefault(dependency, VisitState.UNVISITED);
            if (state == VisitState.VISITING) {
                int startIndex = path.indexOf(dependency);
                List<String> cycleNodes = new ArrayList<>();
                for (int i = startIndex; i < path.size(); i++) {
                    cycleNodes.add(path.get(i).value());
                }
                cycleNodes.add(dependency.value());
                throw new ModuleDependencyException(
                        "Module dependency cycle detected: " + String.join(" -> ", cycleNodes));
            }
            if (state == VisitState.UNVISITED) {
                dfsDetectCycle(dependency, dependencyGraph, visitStates, path);
            }
        }

        path.remove(path.size() - 1);
        visitStates.put(current, VisitState.VISITED);
    }

    private List<ModuleId> resolveShutdownOrder() {
        List<ModuleId> forward;
        if (!lastStartupOrder.isEmpty()) {
            Set<ModuleId> seen = new LinkedHashSet<>(lastStartupOrder);
            List<ModuleId> combined = new ArrayList<>(lastStartupOrder);
            for (ModuleId id : modules.keySet()) {
                if (!seen.contains(id)) {
                    combined.add(id);
                }
            }
            forward = combined;
        } else {
            try {
                forward = resolveStartupOrder();
            } catch (ModuleDependencyException ex) {
                // Best-effort reverse registration order if shutdown is called before valid graph resolution.
                logger.log(Level.WARNING, "Dependency graph unresolved during shutdown; using registration order", ex);
                forward = new ArrayList<>(modules.keySet());
            }
        }

        List<ModuleId> reversed = new ArrayList<>(forward);
        Collections.reverse(reversed);
        return reversed;
    }

    private String findUnreadyRequiredDependency(ManagedModule managed, boolean requireEnabled) {
        for (ModuleDependency dependency : managed.descriptor.dependencies()) {
            if (!dependency.required()) {
                continue;
            }
            ManagedModule target = modules.get(dependency.moduleId());
            if (target == null) {
                return "required dependency '" + dependency.moduleId() + "' is not registered";
            }
            if (requireEnabled) {
                if (target.state != ModuleState.ENABLED) {
                    return "required dependency '" + dependency.moduleId()
                            + "' is not enabled (state: " + target.state + ")";
                }
            } else {
                if (!target.loaded || target.state == ModuleState.FAILED || target.state == ModuleState.UNLOADED) {
                    return "required dependency '" + dependency.moduleId()
                            + "' is not loaded (state: " + target.state + ")";
                }
            }
        }
        return null;
    }

    private List<ModuleId> findEnabledRequiredDependents(ModuleId targetId) {
        List<ModuleId> dependents = new ArrayList<>();
        for (ManagedModule managed : modules.values()) {
            if (managed.state != ModuleState.ENABLED) {
                continue;
            }
            for (ModuleDependency dependency : managed.descriptor.dependencies()) {
                if (dependency.required() && dependency.moduleId().equals(targetId)) {
                    dependents.add(managed.descriptor.id());
                }
            }
        }
        return dependents;
    }

    private ManagedModule requireModule(ModuleId id) {
        ManagedModule managed = modules.get(id);
        if (managed == null) {
            throw new ModuleRegistrationException("Unknown module ID '" + id + "'");
        }
        return managed;
    }

    private void ensureNotDispatching(String operation) {
        if (eventDispatcher.isDispatching()) {
            throw new ReentrantOperationException(
                    "Reentrant lifecycle call '" + operation
                            + "' is not permitted during event dispatch");
        }
    }

    private void ensureNotInLifecycleCallback(String operation) {
        if (lifecycleCallbackActive) {
            throw new ModuleLifecycleException(
                    "Reentrant lifecycle call '" + operation + "' is not permitted inside a module callback");
        }
    }

    @FunctionalInterface
    private interface LifecycleInvocation {
        void invoke() throws Exception;
    }

    /**
     * Runs module code without holding the manager state lock. Lifecycle transitions remain
     * serialized by {@code lifecycleTransitionLock}, while read-only manager queries stay usable
     * from synchronous event listeners invoked by the callback.
     */
    private void invokeLifecycleCallback(ScopedModuleContext context, LifecycleInvocation invocation)
            throws Exception {
        lock.unlock();
        try {
            invocation.invoke();
        } finally {
            context.deactivate();
            lock.lock();
        }
    }

    private static String formatError(String prefix, Throwable throwable) {
        String detail = throwable.getMessage();
        if (detail == null || detail.isBlank()) {
            return prefix + ": " + throwable.getClass().getSimpleName();
        }
        return prefix + ": " + throwable.getClass().getSimpleName() + ": " + detail;
    }

    private enum VisitState {
        UNVISITED,
        VISITING,
        VISITED
    }

    private static final class ManagedModule {
        private final PluginModule module;
        private final ModuleDescriptor descriptor;
        private final int registrationIndex;
        private final List<AutoCloseable> loadCleanups = Collections.synchronizedList(new ArrayList<>());
        private final List<AutoCloseable> enableCleanups = Collections.synchronizedList(new ArrayList<>());
        private ModuleState state = ModuleState.REGISTERED;
        private boolean loaded;
        private String lastError;
        private Instant lastTransitionAt;
        private RuntimeEventPublisher runtimePublisher;

        private ManagedModule(
                PluginModule module,
                ModuleDescriptor descriptor,
                int registrationIndex,
                Instant registeredAt
        ) {
            this.module = module;
            this.descriptor = descriptor;
            this.registrationIndex = registrationIndex;
            this.lastTransitionAt = registeredAt;
        }

        private void markTransition(ModuleState newState, String error, Instant timestamp) {
            this.state = newState;
            this.lastError = error;
            this.lastTransitionAt = timestamp;
        }

        private void markFailed(String error, Instant timestamp) {
            this.state = ModuleState.FAILED;
            this.lastError = error;
            this.lastTransitionAt = timestamp;
        }
    }

    private enum LifecyclePhase {
        LOAD,
        ENABLE,
        DISABLE,
        UNLOAD
    }

    /**
     * A per-enable-cycle publisher. The active check is its invocation-start boundary: publishes
     * that begin before deactivation may finish, while every later call is rejected.
     */
    private static final class RuntimeEventPublisher implements EventPublisher {
        private final EventDispatcher dispatcher;
        private final ModuleId owner;
        private final AtomicBoolean active = new AtomicBoolean();

        private RuntimeEventPublisher(EventDispatcher dispatcher, ModuleId owner) {
            this.dispatcher = dispatcher;
            this.owner = owner;
        }

        private void activate() {
            active.set(true);
        }

        private void deactivate() {
            active.set(false);
        }

        @Override
        public <E extends DomainEvent> DispatchResult publish(E event) {
            Objects.requireNonNull(event, "event must not be null");
            if (!active.get()) {
                throw new IllegalStateException(
                        "Cannot publish events for module '" + owner + "' while it is not enabled");
            }
            return dispatcher.dispatch(event);
        }
    }

    private final class ScopedModuleContext implements ModuleContext {
        private final ModuleDescriptor descriptor;
        private final List<AutoCloseable> cleanupSink;
        private final LifecyclePhase phase;
        private final RuntimeEventPublisher runtimePublisher;
        private final Object contextStateLock = new Object();
        private volatile boolean active = true;

        private ScopedModuleContext(
                ModuleDescriptor descriptor,
                List<AutoCloseable> cleanupSink,
                LifecyclePhase phase
        ) {
            this(descriptor, cleanupSink, phase, null);
        }

        private ScopedModuleContext(
                ModuleDescriptor descriptor,
                List<AutoCloseable> cleanupSink,
                LifecyclePhase phase,
                RuntimeEventPublisher runtimePublisher
        ) {
            this.descriptor = descriptor;
            this.cleanupSink = cleanupSink;
            this.phase = phase;
            this.runtimePublisher = runtimePublisher;
        }

        @Override
        public ModuleDescriptor descriptor() {
            return descriptor;
        }

        @Override
        public Logger logger() {
            return logger;
        }

        @Override
        public void registerCleanup(AutoCloseable resource) {
            Objects.requireNonNull(resource, "resource must not be null");
            synchronized (contextStateLock) {
                requireActive("register cleanup");
                if (cleanupSink == null) {
                    throw new IllegalStateException(
                            "Cannot register cleanup for module '" + descriptor.id() + "' outside load/enable callback");
                }
                cleanupSink.add(resource);
            }
        }

        @Override
        public <T> void registerService(Class<T> serviceType, T service) {
            synchronized (contextStateLock) {
                requireEnablePhase("register service");
                // An injected registry may use a different guard than the injected dispatcher.
                ensureNotDispatching("registerService");
                ServiceRegistration registration = serviceRegistry.register(
                        descriptor.id(), serviceType, service);
                try {
                    cleanupSink.add(registration::close);
                } catch (RuntimeException ex) {
                    registration.close();
                    throw ex;
                }
            }
        }

        @Override
        public <T> Optional<T> findService(Class<T> serviceType) {
            synchronized (contextStateLock) {
                requireActive("find service");
                return serviceRegistry.find(serviceType);
            }
        }

        @Override
        public <T> T requireService(Class<T> serviceType) {
            synchronized (contextStateLock) {
                requireActive("require service");
                return serviceRegistry.require(serviceType);
            }
        }

        @Override
        public <E extends DomainEvent> EventSubscription subscribe(
                Class<E> eventType,
                EventHandler<? super E> handler
        ) {
            synchronized (contextStateLock) {
                requireEnablePhase("subscribe to events");
                EventSubscription subscription = eventDispatcher.subscribe(
                        descriptor.id(), eventType, handler);
                try {
                    cleanupSink.add(subscription::unsubscribe);
                } catch (RuntimeException ex) {
                    subscription.unsubscribe();
                    throw ex;
                }
                return subscription;
            }
        }

        @Override
        public EventPublisher eventPublisher() {
            synchronized (contextStateLock) {
                requireEnablePhase("obtain runtime event publisher");
                return runtimePublisher;
            }
        }

        @Override
        public <E extends DomainEvent> DispatchResult publish(E event) {
            // The locked check is the publish's start boundary. Dispatch runs outside the monitor
            // so listeners (on any thread) can use this context without deadlocking.
            synchronized (contextStateLock) {
                requireActive("publish event");
            }
            return eventDispatcher.dispatch(event);
        }

        @Override
        public boolean isModuleEnabled(ModuleId moduleId) {
            synchronized (contextStateLock) {
                requireActive("check module state");
                return ModuleManager.this.isModuleEnabled(moduleId);
            }
        }

        private void requireActive(String operation) {
            if (!active) {
                throw new IllegalStateException(
                        "Cannot " + operation + " for module '" + descriptor.id()
                                + "' after its lifecycle callback completed");
            }
        }

        private void requireEnablePhase(String operation) {
            requireActive(operation);
            if (phase != LifecyclePhase.ENABLE || cleanupSink == null) {
                throw new IllegalStateException(
                        "Cannot " + operation + " for module '" + descriptor.id()
                                + "' outside the enable callback");
            }
        }

        private void deactivate() {
            synchronized (contextStateLock) {
                active = false;
            }
        }
    }
}
