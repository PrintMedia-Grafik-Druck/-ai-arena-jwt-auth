package com.terra.vibe.arena.pojo.transport;

import java.util.List;

import com.terra.vibe.arena.pojo.ArenaState;
import com.terra.vibe.arena.pojo.BuildOutput;
import com.terra.vibe.arena.pojo.ProblemState;

public class TestResponse {
	public ArenaState arenaState;
	public ProblemState problemState;
	public BuildOutput output;
	public List<Bonus> bonuses;
}
