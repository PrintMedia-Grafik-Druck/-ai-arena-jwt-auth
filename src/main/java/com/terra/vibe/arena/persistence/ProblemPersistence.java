package com.terra.vibe.arena.persistence;

import java.io.IOException;
import com.terra.vibe.arena.pojo.ProblemState;

public class ProblemPersistence {

	private String root = null;
	private StateHandler handler = null;
	
	public ProblemPersistence(String root) {
		this.root = root;
		handler = new StateHandler(root);
	}
	
	public void saveProblemState(String userId, String contestId, ProblemState ps) throws IOException {
		handler.writePojo("contests/" + contestId + "/users/" + userId + "/problem.json", ps);
	}
	
	public ProblemState loadProblemState(String userId, String contestId) throws IOException {
		return handler.readPojo("contests/" + contestId + "/users/" + userId + "/problem.json", ProblemState.class);
	}		
}
