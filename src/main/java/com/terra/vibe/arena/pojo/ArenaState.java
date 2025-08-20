package com.terra.vibe.arena.pojo;

public class ArenaState {

	// config (read only)
	public int cMaxPromptSpeed;
	public int cMaxProblemSpeed;
	public int cAccuracyBonus;
	public int cMaxPrompts;
	
	//timestamp local
	public long timestamp;
	
	// state (read/write)
	public long asOfMillisSinceStart;
	public int score;

	public int maxAccuracyAttained;
	public int currentAccuracy;
	
	public int promptsUsed;
	public long asOfMillisSincePrompt;
	
	public boolean submitted;
}
