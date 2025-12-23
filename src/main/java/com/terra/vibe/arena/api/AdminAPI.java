package com.terra.vibe.arena.api;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Hashtable;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.terra.vibe.arena.config.ArenaConfig;
import com.terra.vibe.arena.persistence.Persistence;
import com.terra.vibe.arena.pojo.ArenaState;
import com.terra.vibe.arena.pojo.ContestState;
import com.terra.vibe.arena.pojo.CurrentContest;
import com.terra.vibe.arena.pojo.PermanentState;
import com.terra.vibe.arena.pojo.ProblemMetadata;
import com.terra.vibe.arena.pojo.ProblemState;
import com.terra.vibe.arena.pojo.User;

public class AdminAPI {

	public final static int ADVANCE_NOTICE_MILLIS = 60000;

	private ObjectMapper objectMapper;
	public static Map<String, ContestantAPI> contestantAPIs = new HashMap<>();

	public AdminAPI() {
    	objectMapper = new ObjectMapper();
        objectMapper.setSerializationInclusion(Include.NON_NULL);
        objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
	}

	/**
	 * Sets a custom data root directory.
	 * This overrides the configured or default path.
	 *
	 * @param root The absolute path to the arena data directory
	 */
	public void setRoot(String root) {
		ArenaConfig.setDataRoot(root);
	}

	/**
	 * Gets the current data root directory.
	 *
	 * @return The absolute path to the arena data directory
	 */
	public String getRoot() {
		return ArenaConfig.getDataRoot();
	}

	public void newContest(String contestId, long contestLocalStartTime, long contestLength, String problemMetadata) throws IOException {
		long startTime = contestLocalStartTime;
		if (startTime <= 0) {
			startTime = System.currentTimeMillis() + 120000;
		} else if (System.currentTimeMillis() > startTime - ADVANCE_NOTICE_MILLIS) {
			throw new IllegalStateException("you cannot start the contest prior to one minute in the future");
		}
		String folder = ArenaConfig.getContestPath(contestId);
		System.out.println("Starting contest at path " + ArenaConfig.getDataRoot());
		Persistence p = Persistence.getInstance(folder);
		ContestState cs = new ContestState();
		cs.startTimeMillis = startTime;
		cs.endTimeMillis = cs.startTimeMillis + contestLength;
		cs.registeredUsers = new ArrayList<>();
		System.out.println("Problem Metadata: " + problemMetadata);

		cs.problemMetadata = objectMapper.readValue(problemMetadata, ProblemMetadata.class);
		System.out.println("Setting srcFolder to '" + cs.problemMetadata.srcFolder + "'");
		p.cp.saveContestState(cs);
		ArenaState config = new ArenaState();
		config.cAccuracyBonus = 50;
		config.cMaxProblemSpeed = (int) (contestLength/1000L);
		config.cMaxPrompts = 10;
		config.cMaxPromptSpeed = 180;
		ContestantAPI ca = new ContestantAPI(this, folder, contestId, config);
		contestantAPIs.put(contestId, ca);
	}

	public CurrentContest getCurrentContest() throws IOException {
		Map<String, ContestState> allContests = getAllContestStates(); 
		ContestState result = null;
		String name = null;
		// return active
		System.out.println("Getting all states for contests");
		for (String cid : allContests.keySet()) {
			ContestState cs = allContests.get(cid);
			System.out.println("Getting state for contest " + cid);
			if (cs.active()) { 
				System.out.println("Found an active contest: " + cid);
				name = cid; result = cs; break; 
			}
		}
		// or return next contest starting within 30 days
		if (result == null) {
			System.out.println("No active contest found. Looking for future contest.");
			long now = System.currentTimeMillis();
			long next = now + 1000L * 60L * 60L * 24L * 30L; // month max
			for (String cid : allContests.keySet()) {
				System.out.println("Getting state for contest " + cid);
				ContestState cs = allContests.get(cid);
				System.out.println("Now      : " + now);
				System.out.println("StartTime: " + cs.startTimeMillis);
				System.out.println("Next     : " + next);
				if (cs.startTimeMillis >= now && cs.startTimeMillis <= next) { 
					System.out.println("Found a future contest: " + cid);
					name = cid; next = cs.startTimeMillis; result = cs; break; 
				}
			}			
		}
		System.out.println("Current Contest is " + result);
		if (result == null) return null;
		CurrentContest cc = new CurrentContest();
		cc.contestName = name;
		cc.startTime = result.startTimeMillis;
		return cc;
	}
	
    /**
     * Retrieves the ContestState for all contests by reading their respective
     * folders.
     *
     * @return A List of ContestState objects for all found contests.
     * @throws IOException 
     */
    private Map<String, ContestState> getAllContestStates() throws IOException {
        Map<String, ContestState> allContests = new HashMap<>();
        File contestsFolder = new File(ArenaConfig.getContestsPath());

        // Check if the contests directory exists and is a directory
        if (contestsFolder.exists() && contestsFolder.isDirectory()) {
            File[] contestFolders = contestsFolder.listFiles(File::isDirectory);

            if (contestFolders != null) {
                for (File folder : contestFolders) {
                    String contestId = folder.getName();
                	System.out.println("Getting contest state for contestId " + contestId);
                    ContestState state = getContestState(contestId);
                    if (state != null) {
                    	System.out.println("Found contest state for contestId " + contestId + ":\n" + state);
                    	allContests.put(contestId, state);
                    } else {
                    	System.out.println("No contest state found for contestId " + contestId);
                    }
                }
            }
        } else {
            System.err.println("Contests directory not found at: " + contestsFolder.getAbsolutePath());
            throw new IOException("Contests directory not found at: " + contestsFolder.getAbsolutePath());
        }

        return allContests;
    }

    public ContestState getContestState(String contestId) throws IOException {
		String folder = ArenaConfig.getContestPath(contestId);
		Persistence p = Persistence.getInstance(folder);
		return p.cp.loadContestState();
	}
	
    /**
     * Retrieves the contents of the source folder for a given contest.
     * The method finds the `srcFolder` from the contest's `ProblemMetadata`
     * and reads all files within that directory.
     *
     * @param contestId The ID of the contest.
     * @return A Hashtable mapping file paths relative to the `srcFolder` to their contents.
     * @throws IOException If the contest, problem metadata, or source folder cannot be found.
     */
	public Hashtable<String, String> getSrcFolderContents(String contestId) throws IOException {
		ContestState contestState = getContestState(contestId);
		if (contestState == null || contestState.problemMetadata == null || contestState.problemMetadata.srcFolder == null) {
			throw new IOException("Problem metadata or source folder not found for contest: " + contestId);
		}

		String srcFolder = contestState.problemMetadata.srcFolder;
		Path folderPath = Paths.get(srcFolder);

		if (!Files.exists(folderPath) || !Files.isDirectory(folderPath)) {
			throw new IOException("Source folder does not exist or is not a directory: " + folderPath);
		}

		Hashtable<String, String> fileContents = new Hashtable<>();
		try (Stream<Path> paths = Files.walk(folderPath)) {
			paths.filter(Files::isRegularFile)
					.forEach(filePath -> {
						try {
							String content = Files.readString(filePath);
							String relativePath = folderPath.relativize(filePath).toString().replace("\\", "/");
							System.out.println("Putting " + relativePath);
							fileContents.put(relativePath, content);
						} catch (IOException e) {
							System.err.println("Failed to read file: " + filePath);
							// Do not re-throw here, just log and continue to process other files
						}
					});
		}
		return fileContents;
	}

	/**
     * Reads the content of a single file given a contest ID and a relative file path.
     * This method is a companion to `getSrcFolderContents` and handles single file retrieval.
     *
     * @param contestId The ID of the contest.
     * @param filePath The relative path to the file within the contest's source folder.
     * @return The content of the file as a String.
     * @throws IOException If the file does not exist, or if the `srcFolder` is not found in the contest metadata.
     */
    public String getSrcFileContent(String contestId, String filePath) throws IOException {
        ContestState contestState = getContestState(contestId);
        if (contestState == null || contestState.problemMetadata == null || contestState.problemMetadata.srcFolder == null) {
            throw new IOException("Problem metadata or source folder not found for contest: " + contestId);
        }

        String srcFolder = contestState.problemMetadata.srcFolder;
        Path folderPath = Paths.get(srcFolder);
        
        // Security check to prevent directory traversal attacks
        Path fullPath = folderPath.resolve(filePath).normalize();
        if (!fullPath.startsWith(folderPath)) {
            throw new IOException("Attempted directory traversal detected. The requested file is outside the source directory.");
        }

        // Check if the path points to a file that exists
        if (!Files.exists(fullPath) || !Files.isRegularFile(fullPath)) {
            throw new IOException("File not found or is not a regular file: " + fullPath);
        }

        return Files.readString(fullPath);
    }
    
	public boolean registerUser(String contestId, String userId) throws IOException {
		boolean alreadyRegistered = false;
		String folder = ArenaConfig.getContestPath(contestId);
		Persistence p = Persistence.getInstance(folder);
		ContestState cs = p.cp.loadContestState();
		if (cs.startTimeMillis > System.currentTimeMillis()) {
			User user = new User();
			user.userId = userId;
			user.firstName = userId;
			user.lastName = userId;
			if (cs.registeredUsers == null) cs.registeredUsers = new ArrayList<User>();
			if (cs.registeredUsers.contains(user)) {
				alreadyRegistered = true;
				// deprecating all this to simply return data because you are
				// just joining the contest and already registered

				// removeUser(user, folder);
				//cs.registeredUsers.remove(user);
				// later do this
				//throw new IllegalStateException("Cannot register after contest starts");
			} else {
				cs.registeredUsers.add(user);
			}
			p.cp.saveContestState(cs);
			ArenaState as = contestantAPIs.get(contestId).getUntouchedTimeBasedArenaState();
			ProblemState prs = contestantAPIs.get(contestId).getUntouchedTimeBasedProblemState();
			PermanentState pes = contestantAPIs.get(contestId).getUntouchedTimeBasedPermanentState();
			p.ap.saveArenaState(userId, contestId, as);
			p.prp.saveProblemState(userId, contestId, prs);
			p.pep.savePermanentState(userId, contestId, pes);
		} else {
			throw new IllegalStateException("Cannot register after contest starts");
		}
		return alreadyRegistered;
	}

    public void removeUser(User user, String rootFolder) {
        // Construct the full path to the folder to remove.
        // This is the same logic as your original code.
        Path folderToRemovePath = Paths.get(rootFolder, user.userId);

        System.out.println("Attempting to remove folder: " + folderToRemovePath);

        // Check if the folder exists to prevent errors.
        if (Files.exists(folderToRemovePath)) {
            try {
                // Use a stream to walk the directory tree in reverse order.
                // This ensures that all files are deleted before their parent
                // directories, which is necessary for a successful deletion.
                Files.walk(folderToRemovePath)
                     .sorted(Comparator.reverseOrder())
                     .forEach(path -> {
                         try {
                             Files.delete(path);
                             System.out.println("Successfully deleted: " + path);
                         } catch (IOException e) {
                             // Log an error if a specific file or folder cannot be deleted.
                             System.err.println("Failed to delete " + path + ": " + e.getMessage());
                         }
                     });
                System.out.println("Successfully removed user folder.");
            } catch (IOException e) {
                // Handle the case where the directory walk fails.
                System.err.println("An I/O error occurred during folder deletion: " + e.getMessage());
            }
        } else {
            System.out.println("The user folder does not exist, so no action was taken.");
        }
    }
	
	public Hashtable<String, PermanentState> getPermanentStates(String contestId) throws IOException {
		String folder = ArenaConfig.getContestPath(contestId);
		Persistence p = Persistence.getInstance(folder);
		ContestState cs = p.cp.loadContestState();
		Hashtable<String, PermanentState> result = new Hashtable<>();
		for (User u : cs.registeredUsers) {
			PermanentState ps = p.pep.loadPermanentState(u.userId, contestId);
			result.put(u.userId, ps);
		}
		return result;
	}
}
