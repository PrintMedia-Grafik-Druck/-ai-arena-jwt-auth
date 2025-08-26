package com.terra.vibe.arena.pojo;

import java.util.List;

public class ContestState {
	public boolean active() {
		long s = System.currentTimeMillis();
		if (s < endTimeMillis && s >= startTimeMillis) return true;
		return false;
	}
	public long startTimeMillis;
	public long endTimeMillis;
	public List<User> registeredUsers;
	public ProblemMetadata problemMetadata;
}
