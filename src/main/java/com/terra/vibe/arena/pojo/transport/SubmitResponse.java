package com.terra.vibe.arena.pojo.transport;

import java.util.List;

import com.terra.vibe.arena.pojo.ArenaState;
import com.terra.vibe.arena.pojo.PermanentState;
import com.terra.vibe.arena.pojo.ProblemState;

public class SubmitResponse {
	public ArenaState arenaState;
	public ProblemState problemState;
	public PermanentState permanentState;
	public List<Bonus> bonuses;
}
