package com.terra.vibe.arena.pojo;

import java.util.List;

public class ContestState {
	public boolean active() {
		long s = System.currentTimeMillis();
		if (s < endTimeMillis && s >= startTimeMillis)
			return true;
		return false;
	}

	public String contestId;
	public long startTimeMillis;
	public long endTimeMillis;
	public List<User> registeredUsers;
	public ProblemMetadata problemMetadata;

	public String toString() {
		return "" +
				"Contest State:\n" +
				"startTime: " + startTimeMillis + "\n" +
				"startTime: " + startTimeMillis + "\n" +
				"(Starts in): " + (startTimeMillis - System.currentTimeMillis()) + "\n" +
				"Num Users: " + (registeredUsers == null ? 0 : registeredUsers.size()) + "\n" +
				"Problem: " + problemMetadata + "\n";
	}
}
