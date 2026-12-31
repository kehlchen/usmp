package dev.kehlchen.ultimatesmp.core.module;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.ultimatesmp.api.event.DefaultEventDispatcher;
import dev.kehlchen.ultimatesmp.api.event.DomainEvent;
import dev.kehlchen.ultimatesmp.api.event.EventPublisher;
import dev.kehlchen.ultimatesmp.api.module.ModuleContext;
import dev.kehlchen.ultimatesmp.api.module.ModuleDescriptor;
import dev.kehlchen.ultimatesmp.api.module.ModuleId;
import dev.kehlchen.ultimatesmp.api.module.PluginModule;
import dev.kehlchen.ultimatesmp.core.event.DefaultEventDispatcher;
import dev.kehlchen.ultimatesmp.core.service.DefaultServiceRegistry;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class RuntimeEventPublisherTest {
    private static final ModuleId MODULE_ID = ModuleId.of("runtime-publisher");

    private record TestEvent(Instant occurredAt, String value) implements DomainEvent {
    }

    @Test
    void publisherWorksAfterEnableAndIsInvalidatedAcrossDisableAndReenable() {
        Logger logger = Logger.getLogger("runtime-event-publisher-test");
        DefaultEventDispatcher dispatcher = new DefaultEventDispatcher(logger);
        ModuleManager manager = new ModuleManager(
                logger,
                java.time.Clock.systemUTC(),
                new DefaultServiceRegistry(),
                dispatcher);
        AtomicReference<EventPublisher> currentPublisher = new AtomicReference<>();
        List<String> received = new ArrayList<>();

        manager.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of(MODULE_ID.value(), "Runtime Publisher", "1.0.0");
            }

            @Override
            public void onEnable(ModuleContext context) {
                currentPublisher.set(context.eventPublisher());
                context.subscribe(TestEvent.class, event -> received.add(event.value()));
            }
        });

        assertTrue(manager.startAll().isSuccess());
        EventPublisher firstPublisher = currentPublisher.get();
        assertEquals(1, firstPublisher.publish(event("first")).listenerCount());
        assertEquals(List.of("first"), received);

        manager.disableModule(MODULE_ID);
        assertThrows(IllegalStateException.class, () -> firstPublisher.publish(event("after-disable")));

        manager.enableModule(MODULE_ID);
        EventPublisher secondPublisher = currentPublisher.get();
        assertTrue(firstPublisher != secondPublisher, "Each enable cycle must receive a fresh publisher");
        assertThrows(IllegalStateException.class, () -> firstPublisher.publish(event("stale")));
        assertEquals(1, secondPublisher.publish(event("second")).listenerCount());
        assertEquals(List.of("first", "second"), received);

        manager.shutdownAll();
        assertThrows(IllegalStateException.class, () -> secondPublisher.publish(event("after-unload")));
        assertEquals(List.of("first", "second"), received);
    }

    private static TestEvent event(String value) {
        return new TestEvent(Instant.now(), value);
    }
}
