# ADR 0006 – Module-Owned Service Registry and Synchronous Domain Events

- Status: Accepted for initial implementation
- Date: 2026-12-31
- Context: Feature modules need to collaborate through narrow interfaces and immutable domain events without depending on Bukkit/Paper objects, SQL, or global static state. Services and event listeners must follow module lifecycle ownership and be safe against duplicate registration and re-entrant event mutations.
- Decision:
  - Provide a type-keyed service registry (`ServiceRegistry` read contract, `ModuleServiceRegistry` owner-aware contract) implemented by `DefaultServiceRegistry` using an injected runtime `ReentrancyGuard`. One exact service type may be registered at a time; duplicate registration is rejected. Registration returns an idempotent `ServiceRegistration` handle, and explicit removal requires matching module ownership.
  - Provide immutable domain event contracts (`DomainEvent`, `EventHandler`, `EventSubscription`, `DispatchResult`) and a synchronous `EventDispatcher` implemented by `DefaultEventDispatcher`. Listener delivery follows global subscription registration order and supports supertype subscriptions. Listener exceptions are logged and returned in `DispatchResult` without aborting later listeners.
  - Bind services and event subscriptions to the owning module through a lifecycle-scoped `ModuleContext`. Registration is only available during `onEnable`, is automatically rolled back on failed enable, removed on disable/unload, and must be re-registered on re-enable. `ModuleManager` also enforces owner cleanup as a safety net.
  - Serialize dispatch and lifecycle-gated mutations with explicit locks. The subscription-state lock is never held while listeners run; dispatch passes are serialized by a separate dispatch lock that module lifecycle cleanup never acquires, avoiding lock inversion between handlers calling module APIs and concurrent lifecycle cleanup.
  - Linearize each listener's invocation-start reservation and subscription removal under the subscription-state lock. A successful reservation means the callback is considered in flight and may finish even if cleanup follows before the handler's first Java instruction; if unsubscription or owner cleanup wins the lock first, the callback is skipped and cannot start. This contract avoids holding dispatcher locks while executing callbacks and therefore preserves the lock-order guarantee for handlers that call module APIs.
  - Snapshot ordering is fixed before callbacks. Same-thread recursive dispatch, subscription changes during dispatch, service registration/removal during dispatch, and module lifecycle transitions (`register`, `startAll`, `enableModule`, `disableModule`, `shutdownAll`) during dispatch throw `ReentrantOperationException` before cleanup begins.
- Alternatives considered:
  - Static global service locator: rejected because it hides dependencies and complicates lifecycle cleanup and tests.
  - Allowing nested synchronous event dispatch: rejected for the initial dispatcher because it makes ordering and mutation safety ambiguous. A future ordered queue can be added without changing event contracts.
  - Priority-based listener ordering: deferred; deterministic registration order is sufficient for the foundation and avoids arbitrary tie-breaking.
- Consequences:
  - Modules should use constructor injection where dependencies are known at composition time and use scoped `ModuleContext` service lookup for runtime cross-module services.
  - Consumers holding a direct service reference after unload are not proxied; lifecycle dependencies and module disable rules must prevent active consumers while a provider is unloaded.
  - Events are synchronous and must not perform blocking I/O. Async/queued dispatch and durable outbox semantics can be introduced later for persistence-backed transitions without changing the immutable event contracts.
