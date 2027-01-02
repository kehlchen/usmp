package dev.kehlchen.ultimatesmp.persistence;

import dev.kehlchen.ultimatesmp.api.module.ModuleContext;
import dev.kehlchen.ultimatesmp.api.module.ModuleDependency;
import dev.kehlchen.ultimatesmp.api.module.ModuleDescriptor;
import dev.kehlchen.ultimatesmp.api.module.ModuleId;
import dev.kehlchen.ultimatesmp.api.module.PluginModule;
import dev.kehlchen.ultimatesmp.core.CoreModule;
import dev.kehlchen.ultimatesmp.persistence.api.Database;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * Puts the database under the module lifecycle.
 *
 * <p>Connecting and migrating is slow, so it happens in {@link #prepare()} before the module is
 * enabled. Enabling fails unless preparation succeeded, therefore an ENABLED persistence module
 * always has a ready database, and modules that require {@link #ID} cannot start earlier.
 * To re-enable after a disable, call {@code prepare()} again first.
 */
public final class PersistenceModule implements PluginModule {
    public static final ModuleId ID = ModuleId.of("persistence");

    private final ModuleDescriptor descriptor;
    private final Supplier<PersistentDatabase> factory;
    private PersistentDatabase database;
    private CompletableFuture<Void> preparation;

    public PersistenceModule(String version, Supplier<PersistentDatabase> factory) {
        this.descriptor = ModuleDescriptor.of(
                ID.value(), "Persistence", version, ModuleDependency.required(CoreModule.ID));
        this.factory = Objects.requireNonNull(factory, "factory");
    }

    @Override
    public ModuleDescriptor descriptor() {
        return descriptor;
    }

    /** Starts a database asynchronously, unless one is already starting or ready. */
    public synchronized CompletableFuture<Void> prepare() {
        if (preparation != null && !preparation.isCompletedExceptionally()) {
            return preparation;
        }
        release(); // drops a previously failed attempt
        try {
            database = factory.get();
            preparation = database.start();
        } catch (RuntimeException ex) {
            preparation = CompletableFuture.failedFuture(ex);
        }
        return preparation;
    }

    @Override
    public synchronized void onEnable(ModuleContext context) {
        if (database == null || !database.isReady()) {
            throw new IllegalStateException("The database is not ready; prepare() must succeed first");
        }
        context.registerCleanup(this::release);
        context.registerService(Database.class, database);
    }

    /** Closes the database if any. Data stays on disk. Idempotent. */
    public synchronized void release() {
        if (database != null) {
            database.close();
            database = null;
        }
        preparation = null;
    }
}
