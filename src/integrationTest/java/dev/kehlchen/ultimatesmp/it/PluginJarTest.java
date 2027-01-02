package dev.kehlchen.ultimatesmp.it;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Properties;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The distributable JAR must carry its JDBC drivers, natives included. */
@Tag("harness")
class PluginJarTest {
    @Test
    void containsWorkingDrivers(@TempDir Path directory) throws Exception {
        URL jar = Path.of(System.getProperty("paperIt.pluginJar")).toUri().toURL();
        // Platform parent: nothing from the test or build class path can stand in for the JAR.
        try (URLClassLoader loader = new URLClassLoader(new URL[] {jar}, ClassLoader.getPlatformClassLoader())) {
            assertNotNull(loader.findResource("config.yml"));
            assertNotNull(loader.findResource("dev/kehlchen/ultimatesmp/persistence/PersistenceModule.class"));
            assertNull(loader.findResource("module-info.class"));

            Driver sqlite = (Driver) loader.loadClass("org.sqlite.JDBC").getConstructor().newInstance();
            try (Connection connection = sqlite.connect("jdbc:sqlite:" + directory.resolve("jar.db"), new Properties());
                    Statement statement = connection.createStatement();
                    ResultSet result = statement.executeQuery("SELECT 1")) {
                result.next();
                assertEquals(1, result.getInt(1));
            }
            assertNotNull(loader.loadClass("org.mariadb.jdbc.Driver").getConstructor().newInstance());
        }
    }
}
