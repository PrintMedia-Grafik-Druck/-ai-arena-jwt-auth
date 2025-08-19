package com.example.vibecoder;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map; // Import for Map

public class VibeCoderAPI {

    // Base directory for the project files
    private static final String LAMBDA_WARMER_PROJECT_DIR = "/opt/tomcat/bin/lambda-warmer-project";
    private static final Path PROJECT_ROOT = Paths.get(LAMBDA_WARMER_PROJECT_DIR);
    private static final Path MAIN_JAVA_DIR = PROJECT_ROOT.resolve("src/main/java/com/example/lambda");
    private static final Path TEST_JAVA_DIR = PROJECT_ROOT.resolve("src/test/java/com/example/lambda");
    private static final Path PROJECT_ROOT_DIR = PROJECT_ROOT;

    // Specific file names for project structure
    private static final String POM_XML_FILE = "pom.xml";
    private static final String LAMBDA_WARMUP_CONFIG_FILE = "LambdaWarmUpConfig.java";
    private static final String LAMBDA_MANAGER_INTERFACE_FILE = "LambdaManager.java";
    private static final String LAMBDA_MANAGER_TEST_FILE = "LambdaManagerTest.java";

    // Directory and filename for UI state persistence
    private static final Path UI_STATE_DIR = Paths.get("c:/tmp/vibecoder_ui_states"); // Using /tmp for transient storage
    private static final String UI_STATE_FILE_PREFIX = "ui_state_"; // Prefix for user-specific files
    private static final String UI_STATE_FILE_EXTENSION = ".json"; // JSON file extension

    // ObjectMapper for JSON serialization/deserialization
    private static final ObjectMapper objectMapper = new ObjectMapper()
        .enable(SerializationFeature.INDENT_OUTPUT); // Pretty print JSON for readability

    /**
     * Copies a resource file from the classpath to a target path in the file system.
     * @param resourceName The name of the resource to copy.
     * @param targetPath The destination path in the file system.
     * @throws IOException If an I/O error occurs during copying.
     */
    private static void copyResourceFile(String resourceName, Path targetPath) throws IOException {
        InputStream inputStream = VibeCoderAPI.class.getClassLoader().getResourceAsStream("com/example/lambda/" + resourceName);
        if (inputStream == null) {
            inputStream = VibeCoderAPI.class.getClassLoader().getResourceAsStream(resourceName); // Try root if not in package
        }
        if (inputStream != null) {
            Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
            System.out.println("Copied resource: " + resourceName + " to " + targetPath);
        } else {
            System.err.println("Resource not found: " + resourceName);
        }
    }
    
    /**
     * Initializes the Maven project structure by creating necessary directories and copying essential files.
     */
    static void createMavenProjectStructure() {
        System.out.println("Lambda Warmer project structure initialized via static block.");
        try {
            // Ensure directories exist
            Files.createDirectories(MAIN_JAVA_DIR);
            Files.createDirectories(TEST_JAVA_DIR);
            Files.createDirectories(UI_STATE_DIR); // Ensure UI state directory exists

            // Copy files
            copyResourceFile(LAMBDA_WARMUP_CONFIG_FILE, MAIN_JAVA_DIR.resolve(LAMBDA_WARMUP_CONFIG_FILE));
            copyResourceFile(LAMBDA_MANAGER_INTERFACE_FILE, MAIN_JAVA_DIR.resolve(LAMBDA_MANAGER_INTERFACE_FILE));
            copyResourceFile(LAMBDA_MANAGER_TEST_FILE, TEST_JAVA_DIR.resolve(LAMBDA_MANAGER_TEST_FILE));
            copyResourceFile(POM_XML_FILE, PROJECT_ROOT_DIR.resolve(POM_XML_FILE));

        } catch (IOException e) {
            e.printStackTrace();
            System.err.println("Error initializing project structure: " + e.getMessage());
        }
    }

    /**
     * Recursively builds a list of ProjectItem objects representing the file system structure
     * starting from the currentPath relative to the projectRootPath.
     * @param currentPath The current path to scan.
     * @param projectRootPath The root path of the project for calculating relative paths.
     * @return A list of ProjectItem objects.
     * @throws IOException If an I/O error occurs during directory listing.
     */
    static List<ProjectItem> buildProjectStructure(Path currentPath, Path projectRootPath) throws IOException {
        List<ProjectItem> items = new ArrayList<>();

        // Basic check: if the path doesn't exist or isn't a directory, return empty.
        if (!Files.exists(currentPath) || !Files.isDirectory(currentPath)) {
            System.out.println("Skipping path (not found or not directory): " + currentPath.toAbsolutePath());
            return items;
        }

        System.out.println("Scanning directory: " + currentPath.toAbsolutePath());

        // Use try-with-resources for DirectoryStream to ensure it's closed properly
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(currentPath)) {
            for (Path entry : stream) {
                String name = entry.getFileName().toString();
                // Calculate the relative path from the project's root using Path.relativize()
                String relativePath = projectRootPath.relativize(entry).toString();
                boolean isDirectory = Files.isDirectory(entry);

                System.out.println("Found: " + name + " (Relative Path: " + relativePath + ", Is Directory: " + isDirectory + ")");

                items.add(new ProjectItem(name, relativePath, isDirectory));

                // If it's a directory, recurse into it
                if (isDirectory) {
                    items.addAll(buildProjectStructure(entry, projectRootPath));
                }
            }
        } catch (IOException e) {
            // Log the error and re-throw to be handled by the calling method
            System.err.println("Error listing directory " + currentPath.toAbsolutePath() + ": " + e.getMessage());
            throw e;
        }
        return items;
    }

    // Helper classes for JSON serialization (Getters and Setters omitted for brevity in code block, but are required)

    public static class PromptRequest {
        private String prompt;
        // Getters and Setters
        public String getPrompt() { return prompt; }
        public void setPrompt(String prompt) { this.prompt = prompt; }
    }

    public static class CodeResponse {
        private String code;
        // Getters and Setters
        public CodeResponse(String code) { this.code = code; }
        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
    }

    public static class SubmitRequest {
        private String code;
        // Getters and Setters
        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
    }

    public static class TestResult {
        private boolean testsPassed;
        // Getters and Setters
        public TestResult(boolean testsPassed) { this.testsPassed = testsPassed; }
        public boolean isTestsPassed() { return testsPassed; }
        public void setTestsPassed(boolean testsPassed) { this.testsPassed = testsPassed; }
    }

    public static class ProjectItem {
        private String name;
        private String path;
        private boolean directory;
        // Getters and Setters
        public ProjectItem(String name, String path, boolean directory) {
            this.name = name; this.path = path; this.directory = directory;
        }
        public String getName() { return name; }
        public String getPath() { return path; }
        public boolean isDirectory() { return directory; }
    }

    /**
     * Represents the request body for saving UI state.
     */
    public static class UIStateRequest {
        private String userId;
        private Map<String, Object> uiState;
        // Getters and Setters
        public String getUserId() { return userId; }
        public void setUserId(String userId) { this.userId = userId; }
        public Map<String, Object> getUiState() { return uiState; }
        public void setUiState(Map<String, Object> uiState) { this.uiState = uiState; }
    }

    /**
     * Represents a simple success response.
     */
    public static class SimpleResponse {
        private String message;
        private boolean success;
        // Getters and Setters
        public SimpleResponse(String message, boolean success) {
            this.message = message; this.success = success;
        }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }
    }
}
