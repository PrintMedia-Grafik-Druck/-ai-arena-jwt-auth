package com.terra.vibe.arena.config;

import com.terra.vibe.arena.pojo.AdminConfig;

import java.io.IOException;
import java.io.InputStream;
import java.util.Hashtable;
import java.util.Properties;

/**
 * Utility class to load admin configuration from properties file.
 */
public class AdminConfigLoader {

    private static final String CONFIG_FILE = "admin-config.properties";
    private static AdminConfig cachedConfig = null;

    /**
     * Loads admin configuration from properties file.
     * Results are cached for subsequent calls.
     *
     * @return AdminConfig object populated from properties file
     * @throws IOException if properties file cannot be read
     */
    public static AdminConfig loadConfig() throws IOException {
        if (cachedConfig != null) {
            return cachedConfig;
        }

        Properties props = new Properties();
        try (InputStream input = AdminConfigLoader.class.getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (input == null) {
                throw new IOException("Unable to find " + CONFIG_FILE + " in classpath");
            }
            props.load(input);
        }

        AdminConfig config = new AdminConfig();
        config.problemSourceDirectory = props.getProperty("problem.source.directory", "");
        config.testCommand = props.getProperty("test.command", "mvn clean package");
        config.problemName = props.getProperty("problem.name", "");
        config.problemDescription = props.getProperty("problem.description", "");
        config.apiBaseUrl = props.getProperty("api.base.url", "/vibe-coder-poc/api/");

        // Load target paths
        config.targetPaths = new Hashtable<>();
        for (String key : props.stringPropertyNames()) {
            if (key.startsWith("targetPaths.")) {
                String fileName = key.substring("targetPaths.".length());
                String path = props.getProperty(key);
                config.targetPaths.put(fileName, path);
            }
        }

        cachedConfig = config;
        return config;
    }

    /**
     * Clears the cached configuration, forcing reload on next call.
     */
    public static void clearCache() {
        cachedConfig = null;
    }
}
