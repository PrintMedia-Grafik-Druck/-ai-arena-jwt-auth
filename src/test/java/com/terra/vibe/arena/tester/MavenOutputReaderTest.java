package com.terra.vibe.arena.tester;

import com.terra.vibe.arena.pojo.BuildOutput;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the MavenOutputReader class.
 * This class tests the parsing logic for Maven build output.
 */
class MavenOutputReaderTest {

    private MavenOutputReader reader;
    private Path tempFile;

    /**
     * Setup method executed before each test.
     * Initializes the MavenOutputReader instance.
     */
    @BeforeEach
    void setUp() {
        reader = new MavenOutputReader();
    }

    /**
     * Teardown method executed after each test.
     * Cleans up the temporary file created during the test.
     */
    @AfterEach
    void tearDown() {
        if (tempFile != null && Files.exists(tempFile)) {
            try {
                Files.delete(tempFile);
            } catch (IOException e) {
                System.err.println("Failed to delete temporary file: " + tempFile + " - " + e.getMessage());
            }
        }
    }

    /**
     * Helper method to create a temporary file with specific content.
     *
     * @param content The lines of text to write to the temporary file.
     * @return The absolute path of the created temporary file.
     * @throws IOException If an I/O error occurs.
     */
    private String createTempFileWithContent(List<String> content) throws IOException {
        tempFile = Files.createTempFile("maven_output_", ".txt");
        Files.write(tempFile, content);
        return tempFile.toAbsolutePath().toString();
    }

    @Test
    @DisplayName("Should correctly parse a successful build with various test outcomes")
    void testSuccessfulBuildWithMixedTestResults() throws IOException {
        List<String> mavenOutput = Arrays.asList(
            "[INFO] Scanning for projects...",
            "[INFO] ------------------------------------------------------------------------",
            "[INFO] Building My Maven Project 1.0-SNAPSHOT",
            "[INFO] ------------------------------------------------------------------------",
            "[INFO] --- maven-compiler-plugin:3.8.1:compile (default-compile) @ my-project ---",
            "[INFO] Nothing to compile - all classes are up to date",
            "[INFO] --- maven-surefire-plugin:2.22.2:test (default-test) @ my-project ---",
            "[INFO] Tests run: 20, Failures: 2, Errors: 1, Skipped: 3",
            "[INFO] Results :",
            "[INFO] Tests run: 20, Failures: 3, Errors: 0, Skipped: 3", // This line should be parsed
            "[INFO] Time elapsed: 1.234 s - Success",
            "[INFO] ------------------------------------------------------------------------",
            "[INFO] BUILD SUCCESS",
            "[INFO] ------------------------------------------------------------------------"
        );
//        String filePath = createTempFileWithContent(mavenOutput);

        BuildOutput result = reader.getBuildOutput(mavenOutput);

        // Assert that all lines were captured
        assertEquals(mavenOutput.size(), result.output.size(), "All output lines should be captured");
        // Verify specific test statistics
        assertEquals(20, result.totalTests, "Total tests should be 20");
        assertEquals(14, result.testsPassed, "Tests passed should be 14 (20 - 3 failed - 3 skipped)");
        assertEquals(3, result.testsFailed, "Tests failed should be 3");
        assertEquals(3, result.testsNotCompleted, "Tests not completed (skipped) should be 3");
    }

    @Test
    @DisplayName("Should correctly parse a build with all tests passed")
    void testSuccessfulBuildAllTestsPassed() throws IOException {
        List<String> mavenOutput = Arrays.asList(
            "[INFO] Scanning for projects...",
            "[INFO] Tests run: 15, Failures: 0, Errors: 0, Skipped: 0",
            "[INFO] BUILD SUCCESS"
        );
//        String filePath = createTempFileWithContent(mavenOutput);

        BuildOutput result = reader.getBuildOutput(mavenOutput);

        assertEquals(15, result.totalTests, "Total tests should be 15");
        assertEquals(15, result.testsPassed, "Tests passed should be 15");
        assertEquals(0, result.testsFailed, "Tests failed should be 0");
        assertEquals(0, result.testsNotCompleted, "Tests not completed should be 0");
    }

    @Test
    @DisplayName("Should correctly parse a build with only failures and no skipped/errors mentioned")
    void testBuildWithOnlyFailures() throws IOException {
        List<String> mavenOutput = Arrays.asList(
            "[INFO] Scanning for projects...",
            "[INFO] Tests run: 5, Failures: 2", // No errors or skipped explicitly mentioned
            "[INFO] BUILD FAILURE"
        );
        //String filePath = createTempFileWithContent(mavenOutput);

        BuildOutput result = reader.getBuildOutput(mavenOutput);

        assertEquals(5, result.totalTests, "Total tests should be 5");
        assertEquals(3, result.testsPassed, "Tests passed should be 3"); // 5 - 2 failed
        assertEquals(2, result.testsFailed, "Tests failed should be 2");
        assertEquals(0, result.testsNotCompleted, "Tests not completed should be 0");
    }

    @Test
    @Disabled
    @DisplayName("Should handle an empty Maven output file")
    void testEmptyFile() throws IOException {
        String filePath = createTempFileWithContent(Arrays.asList());

        BuildOutput result = reader.getBuildOutput(filePath);

        assertTrue(result.output.isEmpty(), "Output list should be empty for an empty file");
        assertEquals(0, result.totalTests, "Total tests should be 0 for an empty file");
        assertEquals(0, result.testsPassed, "Tests passed should be 0 for an empty file");
        assertEquals(0, result.testsFailed, "Tests failed should be 0 for an empty file");
        assertEquals(0, result.testsNotCompleted, "Tests not completed should be 0 for an empty file");
    }

    @Test
    @Disabled
    @DisplayName("Should return default BuildOutput if file does not exist")
    void testFileNotFound() {
        // Provide a non-existent file path
        String nonExistentFilePath = "non_existent_maven_output.txt";

        BuildOutput result = reader.getBuildOutput(nonExistentFilePath);

        // Expect default values if file not found and output list might be empty
        assertNotNull(result, "BuildOutput object should not be null");
        assertTrue(result.output.isEmpty(), "Output list should be empty if file not found");
        assertEquals(0, result.totalTests, "Total tests should be 0");
        assertEquals(0, result.testsPassed, "Tests passed should be 0");
        assertEquals(0, result.testsFailed, "Tests failed should be 0");
        assertEquals(0, result.testsNotCompleted, "Tests not completed should be 0");
    }

    @Test
    @DisplayName("Should correctly parse output with multiple test summary lines, taking the last one")
    void testMultipleTestSummaryLines() throws IOException {
        List<String> mavenOutput = Arrays.asList(
            "[INFO] Tests run: 10, Failures: 1, Errors: 0, Skipped: 0", // First summary (might be for a module)
            "[INFO] Building another-module",
            "[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 1", // Second summary
            "[INFO] Building final-module",
            "[INFO] Tests run: 25, Failures: 3, Errors: 2, Skipped: 5", // Final summary (should be picked)
            "[INFO] BUILD FAILURE"
        );
        //String filePath = createTempFileWithContent(mavenOutput);

        BuildOutput result = reader.getBuildOutput(mavenOutput);

        // The parser currently takes the LAST matched summary line, which is common for overall build summaries.
        assertEquals(25, result.totalTests, "Total tests should be 25 (from last summary)");
        assertEquals(15, result.testsPassed, "Tests passed should be 15 (25 - 3 failed - 2 errors - 5 skipped)");
        assertEquals(5, result.testsFailed, "Tests failed should be 5 (3 failures + 2 errors)");
        assertEquals(5, result.testsNotCompleted, "Tests not completed (skipped) should be 5");
    }
}
