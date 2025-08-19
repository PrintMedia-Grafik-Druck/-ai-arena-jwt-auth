package com.terra.vibe.arena.persistence;

import java.io.IOException;
import com.terra.vibe.arena.pojo.PermanentState;

public class PermanentPersistence {

	private String root = null;
	private StateHandler handler = null;
	
	public PermanentPersistence(String root) {
		this.root = root;
		handler = new StateHandler(root);
	}
	
	public void savePermanentState(String userId, PermanentState ps) throws IOException {
		handler.writePojo(root + "/users/" + userId + "/problem.json", ps);
	}
	
	public PermanentState loadPermanentState(String userId) throws IOException {
		return handler.readPojo(root + "/users/" + userId + "/permanent.json", PermanentState.class);
	}		
}
