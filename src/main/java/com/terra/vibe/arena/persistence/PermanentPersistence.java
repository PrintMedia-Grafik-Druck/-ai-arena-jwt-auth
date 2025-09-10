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
	
	public void savePermanentState(String userId, String contestId, PermanentState ps) throws IOException {
		handler.writePojo("contests/" + contestId + "/users/" + userId + "/permanent.json", ps);
	}
	
	public PermanentState loadPermanentState(String userId, String contestId) throws IOException {
		return handler.readPojo("contests/" + contestId + "/users/" + userId + "/permanent.json", PermanentState.class);
	}		
}
