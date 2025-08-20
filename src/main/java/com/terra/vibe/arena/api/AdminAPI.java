package com.terra.vibe.arena.api;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Hashtable;

import com.terra.vibe.arena.persistence.Persistence;
import com.terra.vibe.arena.pojo.ContestState;
import com.terra.vibe.arena.pojo.PermanentState;
import com.terra.vibe.arena.pojo.User;

public class AdminAPI {

	public final static int ADVANCE_NOTICE_MILLIS = 60000;
	
	private String root = "C:/Users/adamm/arena";
	
	public void setRoot(String root) {
		this.root = root;
	}
	
	public void newContest(String contestId, long contestLocalStartTime, long contestLength, String ProblemMetadata) throws IOException {
		if (System.currentTimeMillis() > contestLocalStartTime - ADVANCE_NOTICE_MILLIS) {
			throw new IllegalStateException("you cannot start the contest prior to one minute in the future");
		}
		String folder = root + "/contests/" + contestId;
		Persistence p = Persistence.getInstance(folder);
		ContestState cs = new ContestState();
		cs.startTimeMillis = contestLocalStartTime;
		cs.endTimeMillis = cs.startTimeMillis + contestLength;
		cs.registeredUsers = new ArrayList<>();
		p.cp.saveContestState(cs);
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
			p.cp.saveContestState(cs);		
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
			PermanentState ps = p.pep.loadPermanentState(u.userId);
			result.put(u.userId, ps);
		}
		return result;
	}
}
