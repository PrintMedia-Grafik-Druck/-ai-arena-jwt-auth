package com.terra.vibe.arena.config;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Centralized configuration for Arena data paths.
 * Supports loading configuration from:
 * 1. System property: -Darena.data.root=/path/to/arena
 * 2. Environment variable: ARENA_DATA_ROOT=/path/to/arena
 * 3. Properties file: arena.properties in classpath
 * 4. Default fallback: User home directory + /arena
 */
public class ArenaConfig {

    private static final String SYSTEM_PROPERTY_KEY = "arena.data.root";
    private static final String ENV_VAR_KEY = "ARENA_DATA_ROOT";
    private static final String PROPERTIES_FILE = "arena.properties";
    private static final String PROPERTIES_KEY = "arena.data.root";

    private static String dataRoot = null;

    /**
     * Gets the configured arena data root directory.
     * Creates the directory structure if it doesn't exist.
     *
     * @return The absolute path to the arena data directory
     */
    public static synchronized String getDataRoot() {
        if (dataRoot == null) {
            dataRoot = loadDataRoot();
            ensureDirectoryStructure(dataRoot);
        }
        return dataRoot;
    }

    /**
     * Explicitly sets the data root directory.
     * Useful for testing or runtime configuration.
     *
     * @param root The absolute path to the arena data directory
     */
    public static synchronized void setDataRoot(String root) {
        dataRoot = root;
        ensureDirectoryStructure(dataRoot);
    }

    /**
     * Loads the data root from various sources in order of priority:
     * 1. System property
     * 2. Environment variable
     * 3. Properties file
     * 4. Default location
     */
    private static String loadDataRoot() {
        // 1. Check system property
        String root = System.getProperty(SYSTEM_PROPERTY_KEY);
        if (root != null && !root.trim().isEmpty()) {
            System.out.println("Arena data root loaded from system property: " + root);
            return root.trim();
        }

        // 2. Check environment variable
        root = System.getenv(ENV_VAR_KEY);
        if (root != null && !root.trim().isEmpty()) {
            System.out.println("Arena data root loaded from environment variable: " + root);
            return root.trim();
        }

        // 3. Check properties file
        root = loadFromPropertiesFile();
        if (root != null && !root.trim().isEmpty()) {
            System.out.println("Arena data root loaded from properties file: " + root);
            return root.trim();
        }

        // 4. Use default location based on OS
        root = getDefaultDataRoot();
        System.out.println("Arena data root using default location: " + root);
        return root;
    }

    /**
     * Loads configuration from arena.properties file in classpath.
     */
    private static String loadFromPropertiesFile() {
        try (InputStream input = ArenaConfig.class.getClassLoader().getResourceAsStream(PROPERTIES_FILE)) {
            if (input != null) {
                Properties prop = new Properties();
                prop.load(input);
                return prop.getProperty(PROPERTIES_KEY);
            }
        } catch (IOException e) {
            System.err.println("Failed to load " + PROPERTIES_FILE + ": " + e.getMessage());
        }
        return null;
    }

    /**
     * Returns the default data root based on the operating system.
     * - Linux/Unix: /var/lib/arena
     * - macOS: ~/Library/Application Support/arena
     * - Windows: %USERPROFILE%\AppData\Local\arena
     */
    private static String getDefaultDataRoot() {
        String os = System.getProperty("os.name").toLowerCase();
        String userHome = System.getProperty("user.home");

        if (os.contains("win")) {
            // Windows: C:\\Users\\username\\AppData\\Local\\arena
            return Paths.get(userHome, "AppData", "Local", "arena").toString();
        } else if (os.contains("mac")) {
            // macOS: /Users/username/Library/Application Support/arena
            return Paths.get(userHome, "Library", "Application Support", "arena").toString();
        } else {
            // Linux/Unix: /home/username/arena or /var/lib/arena if writable
            Path varLibPath = Paths.get("/var", "lib", "arena");
            if (Files.isWritable(varLibPath.getParent())) {
                return varLibPath.toString();
            }
            // Fallback to user home if /var/lib is not writable
            return Paths.get(userHome, "arena").toString();
        }
    }

    /**
     * Creates the necessary directory structure for arena data.
     * Creates: contests/, permanent/, problems/ subdirectories
     */
    private static void ensureDirectoryStructure(String root) {
        try {
            Path rootPath = Paths.get(root);
            Files.createDirectories(rootPath);
            Files.createDirectories(rootPath.resolve("contests"));
            Files.createDirectories(rootPath.resolve("permanent"));
            Files.createDirectories(rootPath.resolve("problems"));

            System.out.println("Arena directory structure verified at: " + root);
        } catch (IOException e) {
            System.err.println("Failed to create arena directory structure at " + root + ": " + e.getMessage());
            throw new RuntimeException("Cannot initialize arena data directory", e);
        }
    }

    /**
     * Gets the path to the contests directory.
     */
    public static String getContestsPath() {
        return Paths.get(getDataRoot(), "contests").toString();
    }

    /**
     * Gets the path to the permanent data directory.
     */
    public static String getPermanentPath() {
        return Paths.get(getDataRoot(), "permanent").toString();
    }

    /**
     * Gets the path to the problems directory.
     */
    public static String getProblemsPath() {
        return Paths.get(getDataRoot(), "problems").toString();
    }

    /**
     * Gets the path for a specific contest.
     *
     * @param contestId The ID of the contest (cannot be null)
     * @return The absolute path to the contest directory
     * @throws IllegalArgumentException if contestId is null
     */
    public static String getContestPath(String contestId) {
        if (contestId == null) {
            throw new IllegalArgumentException("contestId cannot be null");
        }
        return Paths.get(getContestsPath(), contestId).toString();
    }
}
