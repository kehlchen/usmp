package dev.kehlchen.ultimatesmp;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class PluginDescriptorTest {
    @Test
    void pluginDescriptorExistsAndContainsGeneratedMetadata() throws IOException {
        try (InputStream input = getClass().getResourceAsStream("/plugin.yml")) {
            assertNotNull(input, "plugin.yml must be packaged as a resource");
            String descriptor = new String(input.readAllBytes(), StandardCharsets.UTF_8);

            assertTrue(descriptor.contains("name: UltimateSMP"));
            assertTrue(descriptor.contains("version: '" + System.getProperty("projectVersion") + "'"));
            assertTrue(descriptor.contains("main: dev.kehlchen.ultimatesmp.UltimateSMPPlugin"));
            assertTrue(descriptor.contains("api-version: '" + System.getProperty("minecraftVersion") + "'"));
        }
    }
}
