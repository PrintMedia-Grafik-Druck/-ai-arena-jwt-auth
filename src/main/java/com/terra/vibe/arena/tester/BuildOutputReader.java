package com.terra.vibe.arena.tester;

import java.util.List;

import com.terra.vibe.arena.pojo.BuildOutput;

public interface BuildOutputReader {
	public BuildOutput getBuildOutput(String filePath);

	/**
	 * Parses the content of a Maven build output file to extract build
	 * statistics, including total tests, tests passed, failed, and not completed.
	 *
	 * @param filePath The path to the Maven build output text file.
	 * @return A BuildOutput object populated with the parsed data, or a
	 * BuildOutput object with default values and captured output
	 * if parsing fails or no test results are found.
	 */
	BuildOutput getBuildOutput(List<String> output);
}
