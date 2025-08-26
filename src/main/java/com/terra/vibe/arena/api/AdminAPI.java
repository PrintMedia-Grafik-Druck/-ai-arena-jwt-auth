package com.terra.vibe.arena.api;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Hashtable;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.terra.vibe.arena.persistence.Persistence;
import com.terra.vibe.arena.pojo.ArenaState;
import com.terra.vibe.arena.pojo.ContestState;
import com.terra.vibe.arena.pojo.PermanentState;
import com.terra.vibe.arena.pojo.ProblemMetadata;
import com.terra.vibe.arena.pojo.ProblemState;
import com.terra.vibe.arena.pojo.User;

public class AdminAPI {

	public final static int ADVANCE_NOTICE_MILLIS = 60000;
	
	private String root = "C:/Users/adamm/arena";
	private ObjectMapper objectMapper;
	public static Map<String, ContestantAPI> contestantAPIs = new HashMap<>();
	
	public AdminAPI() {
    	objectMapper = new ObjectMapper();
        objectMapper.setSerializationInclusion(Include.NON_NULL);
        objectMapper.enable(SerializationFeature.INDENT_OUTPUT);		
	}
	
	public void setRoot(String root) {
		this.root = root;
	}
	
	public void newContest(String contestId, long contestLocalStartTime, long contestLength, String problemMetadata) throws IOException {
		long startTime = contestLocalStartTime;
		if (startTime <= 0) {
			startTime = System.currentTimeMillis() + 120000;
		} else if (System.currentTimeMillis() > startTime - ADVANCE_NOTICE_MILLIS) {
			throw new IllegalStateException("you cannot start the contest prior to one minute in the future");
		}
		String folder = root + "/contests/" + contestId;
		System.out.println("Starting contest at path " + root);
		Persistence p = Persistence.getInstance(folder);
		ContestState cs = new ContestState();
		cs.startTimeMillis = startTime;
		cs.endTimeMillis = cs.startTimeMillis + contestLength;
		cs.registeredUsers = new ArrayList<>();
		System.out.println("Problem Metadata: " + problemMetadata);
		cs.problemMetadata = objectMapper.readValue(problemMetadata, ProblemMetadata.class);
		p.cp.saveContestState(cs);
		ArenaState config = new ArenaState();
		config.cAccuracyBonus = 50;
		config.cMaxProblemSpeed = 3000;
		config.cMaxPrompts = 10;
		config.cMaxPromptSpeed = 180;
		ContestantAPI ca = new ContestantAPI(this, folder, contestId, config);
		contestantAPIs.put(contestId, ca);
	}
	
	public ContestState getContestState(String contestId) throws IOException {
		String folder = root + "/contests/" + contestId;
		Persistence p = Persistence.getInstance(folder);
		return p.cp.loadContestState();
	}
	
	public void registerUser(String contestId, String userId) throws IOException {
		String folder = root + "/contests/" + contestId;
		Persistence p = Persistence.getInstance(folder);
		ContestState cs = p.cp.loadContestState();
		if (cs.startTimeMillis > System.currentTimeMillis()) {
			User user = new User();
			user.userId = userId;
			user.firstName = userId;
			user.lastName = userId;
			if (cs.registeredUsers == null) cs.registeredUsers = new ArrayList<User>();
			cs.registeredUsers.add(user);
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
	}
	
	public Hashtable<String, PermanentState> getPermanentStates(String contestId) throws IOException {
		String folder = root + "/contests/" + contestId;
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
