package dev.kehlchen.ultimatesmp.api.module;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ModuleDescriptorTest {
    @Test
    void buildsImmutableDescriptorWithRequiredAndOptionalDependencies() {
        List<ModuleDependency> mutable = new ArrayList<>();
        mutable.add(ModuleDependency.required("core"));
        mutable.add(ModuleDependency.optional("activity"));

        ModuleDescriptor descriptor = new ModuleDescriptor(
                ModuleId.of("sleep"),
                "Sleep Quota",
                "1.0.0",
                mutable);

        mutable.clear();
        assertEquals(2, descriptor.dependencies().size());
        assertThrows(UnsupportedOperationException.class, () -> descriptor.dependencies().clear());
    }

    @Test
    void rejectsSelfDependency() {
        assertThrows(
                IllegalArgumentException.class,
                () -> ModuleDescriptor.of("core", "Core", "1.0.0", ModuleDependency.required("core")));
    }

    @Test
    void rejectsDuplicateDependencyTargets() {
        assertThrows(
                IllegalArgumentException.class,
                () -> ModuleDescriptor.of(
                        "sleep",
                        "Sleep",
                        "1.0.0",
                        ModuleDependency.required("core"),
                        ModuleDependency.optional("core")));
    }

    @Test
    void rejectsBlankDisplayNameOrVersion() {
        assertThrows(IllegalArgumentException.class, () -> ModuleDescriptor.of("core", " ", "1.0.0"));
        assertThrows(IllegalArgumentException.class, () -> ModuleDescriptor.of("core", "Core", ""));
    }
}
