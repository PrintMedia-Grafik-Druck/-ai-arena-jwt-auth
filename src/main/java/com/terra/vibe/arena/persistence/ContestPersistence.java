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
		System.out.println("Writing\n" + cs + "\nto\ncontest.json");
		handler.writePojo("contest.json", cs);
	}
	
	public ContestState loadContestState() throws IOException {
		return handler.readPojo("contest.json", ContestState.class);
	}
}
