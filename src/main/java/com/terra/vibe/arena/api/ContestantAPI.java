package com.terra.vibe.arena.api;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import com.terra.vibe.arena.gemini.GeminiService;
import com.terra.vibe.arena.persistence.Persistence;
import com.terra.vibe.arena.pojo.ArenaState;
import com.terra.vibe.arena.pojo.BuildOutput;
import com.terra.vibe.arena.pojo.PermanentState;
import com.terra.vibe.arena.pojo.ProblemMetadata;
import com.terra.vibe.arena.pojo.ProblemState;
import com.terra.vibe.arena.pojo.Submission;
import com.terra.vibe.arena.pojo.transport.AIReply;
import com.terra.vibe.arena.pojo.transport.Bonus;
import com.terra.vibe.arena.pojo.transport.PromptResponse;
import com.terra.vibe.arena.pojo.transport.SubmitResponse;
import com.terra.vibe.arena.pojo.transport.TestResponse;
import com.terra.vibe.arena.tester.MavenOutputReader;

public class ContestantAPI {

	private String root;
	private ArenaState config;
	private String contestId;
	AdminAPI admin;
	private static final AtomicInteger testCounter = new AtomicInteger(0);

	public ContestantAPI(AdminAPI a, String root, String contestId, ArenaState config) {
		this.root = root;
		this.config = config;
		this.contestId = contestId;
		admin = a;
	}

	public ArenaState getUntouchedTimeBasedArenaState() throws IOException {
		ArenaState result = new ArenaState();
		result.timestamp = System.currentTimeMillis();
		result.cAccuracyBonus = config.cAccuracyBonus;
		result.cMaxProblemSpeed = config.cMaxProblemSpeed;
		result.cMaxPrompts = config.cMaxPrompts;
		result.cMaxPromptSpeed = config.cMaxPromptSpeed;
		result.asOfMillisSinceStart = result.timestamp - admin.getContestState(contestId).startTimeMillis;
		result.asOfMillisSincePrompt = result.asOfMillisSinceStart;
		result.currentAccuracy = 0;
		result.maxAccuracyAttained = 0;
		result.promptsUsed = 0;
		result.score = 0;
		result.submitted = false;
		return result;
	}

	public ProblemState getUntouchedTimeBasedProblemState() throws IOException {
		ProblemState result = new ProblemState();
		result.complete = false;
		result.submissions = new ArrayList<>();
		return result;
	}

	public PermanentState getUntouchedTimeBasedPermanentState() throws IOException {
		PermanentState result = new PermanentState();
		result.complete = false;
		result.finalScore = 0;
		result.numPrompts = 0;
		result.numSubmissions = 0;
		result.totalTime = 0;
		return result;
	}

	public ArenaState getArenaState(String userId) throws IOException {
		Persistence p = Persistence.getInstance(root);
		ArenaState curr = p.ap.loadArenaState(userId, contestId);
		System.out.println("Raw arena state: " + curr);
		if (curr == null || curr.cMaxPrompts == 0) {
			curr = getUntouchedTimeBasedArenaState();
			p.ap.saveArenaState(userId, contestId, curr);
		}
		System.out.println("Processed arena state: " + curr);
		return curr;
	}

	private void saveArenaState(String userId, ArenaState as) throws IOException {
		// validate state
		Persistence p = Persistence.getInstance(root);
		p.ap.saveArenaState(userId, contestId, as);
	}

	public ProblemState getProblemState(String userId) throws IOException {
		Persistence p = Persistence.getInstance(root);
		ProblemState curr = p.prp.loadProblemState(userId, contestId);
		if (curr == null) {
			curr = getUntouchedTimeBasedProblemState();
			p.prp.saveProblemState(userId, contestId, curr);
		}
		return curr;
	}

	private void saveProblemState(String userId, ProblemState ps) throws IOException {
		// validate state
		Persistence p = Persistence.getInstance(root);
		p.prp.saveProblemState(userId, contestId, ps);
	}

	public PermanentState getPermanentState(String userId) throws IOException {
		Persistence p = Persistence.getInstance(root);
		PermanentState curr = p.pep.loadPermanentState(userId, contestId);
		if (curr == null) {
			curr = getUntouchedTimeBasedPermanentState();
			p.pep.savePermanentState(userId, contestId, curr);
		}
		return curr;
	}

	private void savePermanentState(String userId, PermanentState ps) throws IOException {
		// validate state
		Persistence p = Persistence.getInstance(root);
		p.pep.savePermanentState(userId, contestId, ps);
	}

	public PromptResponse prompt(String userId, String prompt) throws IOException, InterruptedException {
		long time = System.currentTimeMillis();
		PromptResponse result = new PromptResponse();
		AIReply air = new GeminiService().generateAIReply(prompt, admin.getContestState(contestId).problemMetadata);
		applyPromptToStateAndGetBonuses(userId, air, time, result);
		return result;
	}

	// A helper function to recursively delete a directory
    private static void deleteDirectory(Path path) throws IOException {
        try (Stream<Path> walk = Files.walk(path)) {
            walk.sorted((a, b) -> b.compareTo(a)) // reverse order, so files are deleted before directories
                .forEach(p -> {
                    try {
                        Files.delete(p);
                    } catch (IOException e) {
                        System.err.println("Failed to delete " + p + ": " + e.getMessage());
                    }
                });
        }
    }

	public TestResponse test(String userId, AIReply aiReply) throws IOException {
		long time = System.currentTimeMillis();
		TestResponse result = new TestResponse();

		// 1. Get the ProblemMetadata
		ProblemMetadata pm = admin.getContestState(contestId).problemMetadata;
		
		// 2. Copy the project tree from the source path
		int testNumber = testCounter.incrementAndGet();
		String testPath = Paths.get(root, "contests/", contestId , "users", userId, "tests", String.valueOf(testNumber)).toString();
		System.out.println("Target test path: " + testPath);
		
		// Get the destination directory path
        File destDir = new File(testPath);
        
        // Before creating, check if the directory exists from a previous run and delete it
        if (destDir.exists()) {
            System.out.println("Test directory already exists. Deleting it now.");
            try {
                deleteDirectory(destDir.toPath());
            } catch (IOException e) {
                System.err.println("Error deleting existing test directory: " + e.getMessage());
                // Handle the error or re-throw
            }
        }
        
        // Now, ensure the directory and its parents exist
        if (!destDir.exists()) {
            destDir.mkdirs();
        }

		Path sourcePath = Paths.get(pm.srcFolder);
		System.out.println("Source test path: " + pm.srcFolder);
		try (Stream<Path> walk = Files.walk(sourcePath)) {
			walk.filter(source -> !source.equals(sourcePath)) // Exclude the root directory itself
				.forEach(source -> {
				try {
					Path destination = Paths.get(testPath, sourcePath.relativize(source).toString());
					if (Files.isDirectory(source)) {
						// For a directory, just create it in the destination
						Files.createDirectories(destination);
					} else {
						// For a file, copy it.
						Files.copy(source, destination);
					}
				} catch (FileAlreadyExistsException e) {
					System.err.println("File already exists, skipping copy: " + e.getMessage());
				} catch (IOException e) {
					e.printStackTrace();
					throw new RuntimeException("Failed to copy directory tree", e);
				}
			});
		}

		// Save the file content from the request into the new project folder
		for (String artifactKey : aiReply.artifacts.keySet()) {
			String filePath = pm.targetPaths.get(artifactKey);
			if (filePath != null) {
				Path savePath = Paths.get(testPath, filePath);
				File file = savePath.toFile();
				
				// CRITICAL FIX: Ensure we only try to save to a file path.
				if (file.isDirectory()) {
					System.err.println("Skipping save for directory path: " + savePath);
					continue; // Skip to the next artifact
				}

				File parentDir = file.getParentFile();
				if (!parentDir.exists()) {
					parentDir.mkdirs();
				}
				try (OutputStream os = new FileOutputStream(file)) {
					os.write(aiReply.artifacts.get(artifactKey).getBytes());
				} catch (IOException e) {
					System.err.println("Error saving file content: " + e.getMessage());
					throw new IOException("Failed to save file content for key: " + artifactKey, e);
				}
			}
		}

		// 3. Run the command from problemMetadata
		BuildOutput buildOutput = new BuildOutput();
		try {
			// FIX: Use the full, absolute path to the mvn executable - performed in admin.html as a param
			String[] command = pm.testCommand.split(" ");
			// This line is likely to contain only "mvn", which is what caused the error.
			
			ProcessBuilder pb = new ProcessBuilder(command);
			pb.directory(new File(testPath));
			pb.redirectErrorStream(true);
			Process process = pb.start();

			// Pipe the output to a BuildOutput object
			List<String> outputLines = new ArrayList<>();
			try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
				String line;
				while ((line = reader.readLine()) != null) {
					outputLines.add(line);
				}
			}

			// Read the output and populate the BuildOutput object
			StringBuilder rawOutput = new StringBuilder();
			for(String line : outputLines) {
				rawOutput.append(line).append("\n");
			}
			buildOutput.output = outputLines;

			// Wait for the process to complete and check the exit code
			int exitCode = process.waitFor();
			if (exitCode != 0) {
				System.err.println("Command failed with exit code: " + exitCode);
				// You might want to handle this case specifically, e.g., by setting a flag
				// in the BuildOutput object.
			}
		} catch (Exception e) {
			System.err.println("Error executing command: " + e.getMessage());
			// Handle execution exception, e.g., by setting an error message in BuildOutput
			buildOutput.output.add("Error executing command: " + e.getMessage());
			buildOutput.testsPassed = 0;
			buildOutput.testsFailed = 1;
		}

		result.output = buildOutput;
		applyTestToStateAndGetBonuses(userId, pm, aiReply, time, result);
		return result;
	}

	public SubmitResponse submit(String userId) throws IOException {
		long time = System.currentTimeMillis();
		SubmitResponse result = new SubmitResponse();
		applySubmitToStateAndGetBonuses(userId, time, result);
		return result;
	}

	private void applySubmitToStateAndGetBonuses(String userId, long time, SubmitResponse sr) throws IOException {
		// initial business logic
		sr.bonuses = new ArrayList<Bonus>();
		sr.arenaState = getArenaState(userId);
		sr.problemState = getProblemState(userId);
		sr.permanentState = getPermanentState(userId);
		// update arena state
		long diff = time - sr.arenaState.timestamp;
		long bonusTime = diff + sr.arenaState.asOfMillisSincePrompt;
		if (bonusTime < sr.arenaState.cMaxProblemSpeed * 1000) {
			Bonus bonus = new Bonus();
			bonus.bonusName = "Speedy Solution";
			bonus.bonusPoints = (int) (sr.arenaState.cMaxProblemSpeed * 1000 - bonusTime);
			sr.bonuses.add(bonus);
		}
		int points = 0;
		for (Bonus b : sr.bonuses) {
			points += b.bonusPoints;
		}
		sr.arenaState.asOfMillisSincePrompt = 0;
		sr.arenaState.asOfMillisSinceStart += diff;
		sr.arenaState.timestamp = time;
		sr.arenaState.score += points;
		// update problem state
		sr.problemState.complete = true;
		// update permanent state
		sr.permanentState.numPrompts = sr.arenaState.promptsUsed;
		sr.permanentState.numSubmissions = sr.problemState.submissions.size();
		sr.permanentState.totalTime = sr.arenaState.asOfMillisSinceStart;
		sr.permanentState.finalScore = sr.arenaState.score;
		sr.permanentState.complete = true;
		saveArenaState(userId, sr.arenaState);
		saveProblemState(userId, sr.problemState);
		savePermanentState(userId, sr.permanentState);
	}

	private void applyPromptToStateAndGetBonuses(String userId, AIReply aiReply, long time, PromptResponse pr) throws IOException {
		// initial business logic
		pr.arenaState = getArenaState(userId);
		pr.bonuses = new ArrayList<Bonus>();
		pr.reply = aiReply;
		long diff = time - pr.arenaState.timestamp;
		long bonusTime = diff + pr.arenaState.asOfMillisSincePrompt;
		if (bonusTime < pr.arenaState.cMaxPromptSpeed * 1000) {
			Bonus bonus = new Bonus();
			bonus.bonusName = "Speedy Prompting";
			bonus.bonusPoints = (int) (pr.arenaState.cMaxPromptSpeed * 1000 - bonusTime);
			pr.bonuses.add(bonus);
		}
		int points = 0;
		for (Bonus b : pr.bonuses) {
			points += b.bonusPoints;
		}
		pr.arenaState.asOfMillisSincePrompt = 0;
		pr.arenaState.asOfMillisSinceStart += diff;
		pr.arenaState.timestamp = time;
		pr.arenaState.promptsUsed++;
		pr.arenaState.score += points;
		saveArenaState(userId, pr.arenaState);
	}

	private void applyTestToStateAndGetBonuses(String userId, ProblemMetadata pm, AIReply aiReply, long time, TestResponse tr) throws IOException {
		// initial business logic
		tr.bonuses = new ArrayList<Bonus>();
		tr.arenaState = getArenaState(userId);
		tr.problemState = getProblemState(userId);

		// Use MavenOutputReader to parse the build output
		
		BuildOutput parsedOutput = new MavenOutputReader().getBuildOutput(tr.output.output);
		tr.output = parsedOutput;

		// update arena state
		long diff = time - tr.arenaState.timestamp;
		Bonus bonus = new Bonus();
		bonus.bonusName = "Test Bonus";
		bonus.bonusPoints = 50;
		tr.bonuses.add(bonus);
		int points = 0;
		for (Bonus b : tr.bonuses) {
			points += b.bonusPoints;
		}
		tr.arenaState.asOfMillisSincePrompt += diff;
		tr.arenaState.asOfMillisSinceStart += diff;
		tr.arenaState.timestamp = time;
		tr.arenaState.score += points;
		// update problem state
		Submission s = new Submission();
		s.testsPassed = tr.output.testsPassed;
		s.testsFailed = tr.output.testsFailed;
		s.submissionFiles = new Hashtable<>();
		for (String key : aiReply.artifacts.keySet()) {
			if (!"reply".equalsIgnoreCase(key)) {
				s.submissionFiles.put(key, "file");
			}
		}
		s.timeToSubmitInMillis = tr.arenaState.asOfMillisSinceStart;
		if (tr.problemState.submissions == null) tr.problemState.submissions = new ArrayList<Submission>();
		tr.problemState.submissions.add(s);
		tr.problemState.complete = false;
		saveArenaState(userId, tr.arenaState);
		saveProblemState(userId, tr.problemState);
	}
}
