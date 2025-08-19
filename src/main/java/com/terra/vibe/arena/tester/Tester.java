package com.terra.vibe.arena.tester;

import com.terra.vibe.arena.pojo.BuildOutput;
import com.terra.vibe.arena.pojo.transport.AIReply;

public interface Tester {
	public BuildOutput performTest(String userId, String contestId, AIReply aiReply);
}
