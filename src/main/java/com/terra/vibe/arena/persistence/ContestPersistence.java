package com.terra.vibe.arena.persistence;

import com.terra.vibe.arena.pojo.ContestState;
import java.io.IOException;

public class ContestPersistence {

	private String root = null;
	private StateHandler handler = null;
	
	public ContestPersistence(String root) {
		this.root = root;
		handler = new StateHandler(root);
	}
	
	public void saveContestState(ContestState cs) throws IOException {
		handler.writePojo(root + "/contest.json", cs);
	}
	
	public ContestState loadContestState() throws IOException {
		return handler.readPojo(root + "/contest.json", ContestState.class);
	}
}
