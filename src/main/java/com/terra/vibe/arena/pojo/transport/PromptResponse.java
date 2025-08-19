package com.terra.vibe.arena.pojo.transport;

import java.util.List;

import com.terra.vibe.arena.pojo.ArenaState;

public class PromptResponse {
	public ArenaState arenaState;
	public AIReply reply;
	public List<Bonus> bonuses;
}
