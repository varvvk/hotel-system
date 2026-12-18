package config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ApplicationConfig {
    private static final Logger logger = LoggerFactory.getLogger(ApplicationConfig.class);
    private static final Set<String> SUPPORTED_ENVS = Set.of("dev", "test");

    private final String environment;
    private final int maxGuestsPerRoom;
    private final int minStayNights;
    private final String loggingLevel;
    private final String adminSecret;

    public ApplicationConfig(String environment, int maxGuestsPerRoom, int minStayNights,
                             String loggingLevel, String adminSecret) {
        this.environment = environment;
        this.maxGuestsPerRoom = maxGuestsPerRoom;
        this.minStayNights = minStayNights;
        this.loggingLevel = loggingLevel;
        this.adminSecret = adminSecret;
    }

    public static ApplicationConfig loadFromSystem() {
        String configPath = System.getProperty("app.config");
        if (configPath == null || configPath.isBlank()) {
            logger.error("Configuration path is not specified (-Dapp.config)");
            throw new IllegalStateException("Configuration path is not specified (-Dapp.config)");
        }
        return loadFromFile(Paths.get(configPath), System.getenv("HOTEL_ADMIN_SECRET"));
    }

    public static ApplicationConfig loadFromFile(Path path, String adminSecret) {
        if (path == null || !Files.exists(path)) {
            logger.error("Configuration file not found: {}", path);
            throw new IllegalArgumentException("Configuration file not found: " + path);
        }

        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(path)) {
            props.load(in);
        } catch (IOException e) {
            logger.error("Failed to read configuration file: {}", path, e);
            throw new IllegalStateException("Failed to read configuration file: " + path, e);
        }

        String env = requireNonBlank(props, "app.environment");
        if (!SUPPORTED_ENVS.contains(env)) {
            logger.error("Unsupported environment: {}", env);
            throw new IllegalArgumentException("Unsupported environment: " + env);
        }

        int maxGuests = requirePositiveInt(props, "max.guests.per.room");
        int minNights = requirePositiveInt(props, "min.stay.nights");
        String logLevel = props.getProperty("logging.level", "INFO").trim();

        logger.info("Configuration loaded: env={}, maxGuestsPerRoom={}, minStayNights={}, logLevel={}",
                env, maxGuests, minNights, logLevel);
        return new ApplicationConfig(env, maxGuests, minNights, logLevel, adminSecret);
    }

    private static String requireNonBlank(Properties props, String key) {
        String value = props.getProperty(key);
        if (value == null || value.isBlank()) {
            logger.error("Missing required configuration parameter: {}", key);
            throw new IllegalArgumentException("Missing required parameter: " + key);
        }
        return value.trim();
    }

    private static int requirePositiveInt(Properties props, String key) {
        String raw = requireNonBlank(props, key);
        int parsed;
        try {
            parsed = Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            logger.error("Invalid numeric value for {}: {}", key, raw);
            throw new IllegalArgumentException("Parameter " + key + " must be an integer, got: " + raw);
        }
        if (parsed <= 0) {
            logger.error("Parameter {} must be positive, got: {}", key, parsed);
            throw new IllegalArgumentException("Parameter " + key + " must be positive, got: " + parsed);
        }
        return parsed;
    }

    public String getEnvironment() {
        return environment;
    }

    public int getMaxGuestsPerRoom() {
        return maxGuestsPerRoom;
    }

    public int getMinStayNights() {
        return minStayNights;
    }

    public String getLoggingLevel() {
        return loggingLevel;
    }

    public boolean isValidAdminSecret(String candidate) {
        return adminSecret != null && !adminSecret.isBlank() && adminSecret.equals(candidate);
    }
}