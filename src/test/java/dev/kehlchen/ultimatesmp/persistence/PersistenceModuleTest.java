package dev.kehlchen.ultimatesmp.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.ultimatesmp.api.module.ModuleContext;
import dev.kehlchen.ultimatesmp.api.module.ModuleDependency;
import dev.kehlchen.ultimatesmp.api.module.ModuleDescriptor;
import dev.kehlchen.ultimatesmp.api.module.ModuleId;
import dev.kehlchen.ultimatesmp.api.module.ModuleState;
import dev.kehlchen.ultimatesmp.api.module.PluginModule;
import dev.kehlchen.ultimatesmp.core.CoreModule;
import dev.kehlchen.ultimatesmp.core.module.ModuleManager;
import dev.kehlchen.ultimatesmp.persistence.api.Database;
import dev.kehlchen.ultimatesmp.persistence.migration.CoreMigrations;
import java.nio.file.Path;
import java.time.Clock;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PersistenceModuleTest {
    private static final Logger LOGGER = Logger.getLogger("persistence-module-test");

    @TempDir
    Path directory;

    private PersistenceModule module() {
        return new PersistenceModule("1", () -> PersistentDatabase.create(
                SqliteDatabaseTest.config("data/test.db", 1), directory, CoreMigrations.all(),
                Clock.systemUTC(), LOGGER));
    }

    private ModuleManager manager(PersistenceModule persistence) {
        ModuleManager manager = new ModuleManager(LOGGER, Clock.systemUTC());
        manager.register(new CoreModule("1"));
        manager.register(persistence);
        return manager;
    }

    private ModuleState state(ModuleManager manager, ModuleId id) {
        return manager.diagnostics().stream()
                .filter(diagnostic -> diagnostic.id().equals(id))
                .findFirst().orElseThrow().state();
    }

    @Test
    void cannotBeEnabledBeforeTheDatabaseIsReady() {
        ModuleManager manager = manager(module());
        manager.startAll();
        assertEquals(ModuleState.FAILED, state(manager, PersistenceModule.ID));
        manager.shutdownAll();
    }

    @Test
    void registersTheServiceForDependentsAndRevokesItOnDisable() {
        PersistenceModule persistence = module();
        persistence.prepare().orTimeout(20, TimeUnit.SECONDS).join();
        ModuleManager manager = manager(persistence);
        AtomicReference<Database> seen = new AtomicReference<>();
        manager.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of("consumer", "Consumer", "1",
                        ModuleDependency.required(CoreModule.ID),
                        ModuleDependency.required(PersistenceModule.ID));
            }

            @Override
            public void onEnable(ModuleContext context) {
                seen.set(context.requireService(Database.class));
            }
        });

        assertTrue(manager.startAll().isSuccess());
        assertEquals(1, seen.get().read(tx -> 1).join());
        assertTrue(manager.shutdownAll().isClean());
        assertTrue(seen.get().read(tx -> 1).isCompletedExceptionally());
    }

    @Test
    void canBePreparedAndEnabledAgainAfterADisable() {
        PersistenceModule persistence = module();
        persistence.prepare().orTimeout(20, TimeUnit.SECONDS).join();
        ModuleManager manager = manager(persistence);
        assertTrue(manager.startAll().isSuccess());

        manager.disableModule(PersistenceModule.ID);
        persistence.prepare().orTimeout(20, TimeUnit.SECONDS).join();
        manager.enableModule(PersistenceModule.ID);

        assertEquals(ModuleState.ENABLED, state(manager, PersistenceModule.ID));
        manager.shutdownAll();
    }
}
