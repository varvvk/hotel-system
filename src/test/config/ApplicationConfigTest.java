package config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ApplicationConfigTest {

    @Test
    void shouldLoadDevConfig() {
        ApplicationConfig cfg = ApplicationConfig.loadFromFile(
                Paths.get("config/dev.properties"), "test-token");
        assertEquals("dev", cfg.getEnvironment());
        assertEquals(2, cfg.getMaxGuestsPerRoom());
        assertEquals(1, cfg.getMinStayNights());
        assertTrue(cfg.isValidAdminSecret("test-token"));
    }

    @Test
    void shouldLoadTestConfig() {
        ApplicationConfig cfg = ApplicationConfig.loadFromFile(
                Paths.get("config/test.properties"), null);
        assertEquals("test", cfg.getEnvironment());
        assertEquals(999, cfg.getMaxGuestsPerRoom());
        assertEquals(2, cfg.getMinStayNights());
    }

    @Test
    void shouldFailWhenFileMissing() {
        assertThrows(IllegalArgumentException.class,
                () -> ApplicationConfig.loadFromFile(Paths.get("config/missing.properties"), null));
    }

    @Test
    void shouldFailOnInvalidNumber(@TempDir Path tempDir) throws Exception {
        Path bad = tempDir.resolve("bad.properties");
        Files.writeString(bad, "app.environment=dev\nmax.guests.per.room=abc\nmin.stay.nights=1\n");
        assertThrows(IllegalArgumentException.class,
                () -> ApplicationConfig.loadFromFile(bad, null));
    }

    @Test
    void shouldFailOnUnsupportedEnvironment(@TempDir Path tempDir) throws Exception {
        Path bad = tempDir.resolve("bad-env.properties");
        Files.writeString(bad, "app.environment=prod\nmax.guests.per.room=2\nmin.stay.nights=1\n");
        assertThrows(IllegalArgumentException.class,
                () -> ApplicationConfig.loadFromFile(bad, null));
    }
}