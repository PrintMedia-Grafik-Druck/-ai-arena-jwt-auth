package com.terra.vibe.arena.tester;

import com.terra.vibe.arena.pojo.BuildOutput;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads Maven build output from a specified file path and parses it
 * to extract build and test statistics, populating a BuildOutput POJO.
 */
public class MavenOutputReader implements BuildOutputReader {

    /**
     * Parses the content of a Maven build output file to extract build
     * statistics, including total tests, tests passed, failed, and not completed.
     *
     * @param filePath The path to the Maven build output text file.
     * @return A BuildOutput object populated with the parsed data, or a
     * BuildOutput object with default values and captured output
     * if parsing fails or no test results are found.
     */
    @Override
    public BuildOutput getBuildOutput(String filePath) {
        BuildOutput buildOutput = new BuildOutput();
        buildOutput.output = new ArrayList<>();
        buildOutput.testsPassed = 0;
        buildOutput.testsFailed = 0;
        buildOutput.testsNotCompleted = 0;
        buildOutput.totalTests = 0;

        // Regex to capture test summary lines from Surefire/Failsafe plugin
        // Example: [INFO] Tests run: 10, Failures: 1, Errors: 0, Skipped: 2
        // We capture "Tests run", "Failures", "Errors", "Skipped" counts.
        // For passed tests, we'll calculate them (Tests run - Failures - Errors - Skipped).
        // "Tests run" is the total.
        // "Skipped" maps to "testsNotCompleted".
        Pattern testSummaryPattern = Pattern.compile(
            "Tests run: (\\d+)(?:, Failures: (\\d+))?(?:, Errors: (\\d+))?(?:, Skipped: (\\d+))?"
        );

        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                // Add every line to the raw output list
                buildOutput.output.add(line);

                // Try to match the test summary pattern
                Matcher matcher = testSummaryPattern.matcher(line);
                if (matcher.find()) {
                    // Group 1: Tests run (totalTests) - this is always present
                    buildOutput.totalTests = Integer.parseInt(matcher.group(1));

                    // Group 2: Failures
                    if (matcher.group(2) != null) {
                        buildOutput.testsFailed = Integer.parseInt(matcher.group(2));
                    }

                    // Group 3: Errors (also considered failures in many contexts, but we'll capture separately for now)
                    int errors = 0;
                    if (matcher.group(3) != null) {
                        errors = Integer.parseInt(matcher.group(3));
                    }
                    // Often, errors are combined with failures, but here we'll keep them distinct
                    // or add to failures if specified by a specific Maven convention.
                    // For simplicity, let's add errors to failed tests as is common for a "failed" outcome.
                    buildOutput.testsFailed += errors;


                    // Group 4: Skipped (testsNotCompleted)
                    if (matcher.group(4) != null) {
                        buildOutput.testsNotCompleted = Integer.parseInt(matcher.group(4));
                    }

                    // Calculate tests passed: Total - Failed - Not Completed
                    buildOutput.testsPassed = buildOutput.totalTests - buildOutput.testsFailed - buildOutput.testsNotCompleted;

                    // If a summary line is found, we assume it's the final one for tests
                    // and subsequent summary lines would overwrite, which is fine.
                    // If multiple test modules, you might need to sum them up,
                    // but for a single build summary, the last one is often sufficient.
                }
            }
        } catch (IOException e) {
            // Log the exception or handle it as per your application's error strategy
            System.err.println("Error reading Maven output file: " + e.getMessage());
            // You might want to throw a custom exception or return a BuildOutput
            // with an error status, but for this exercise, we'll return
            // the partially populated object.
        } catch (NumberFormatException e) {
            System.err.println("Error parsing number from Maven output: " + e.getMessage());
        }

        return buildOutput;
    }
}

