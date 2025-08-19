package com.terra.vibe.arena.persistence;

import java.io.IOException;

import com.terra.vibe.arena.pojo.ArenaState;

public class ArenaPersistence {

	private String root = null;
	private StateHandler handler = null;
	
	public ArenaPersistence(String root) {
		this.root = root;
		handler = new StateHandler(root);
	}
	
	public void saveArenaState(String userId, ArenaState as) throws IOException {
		handler.writePojo(root + "/users/" + userId + "/arena.json", as);
	}
	
	public ArenaState loadArenaState(String userId) throws IOException {
		return handler.readPojo(root + "/users/" + userId + "/arena.json", ArenaState.class);
	}
	
}
