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
	
	/**
	 * Provides a human-readable representation of the object's state.
	 * This is useful for debugging and logging.
	 */
	@Override
	public String toString() {
		return "ArenaState[" +
				"cMaxPromptSpeed=" + cMaxPromptSpeed +
				", cMaxProblemSpeed=" + cMaxProblemSpeed +
				", cAccuracyBonus=" + cAccuracyBonus +
				", cMaxPrompts=" + cMaxPrompts +
				", timestamp=" + timestamp +
				", asOfMillisSinceStart=" + asOfMillisSinceStart +
				", score=" + score +
				", maxAccuracyAttained=" + maxAccuracyAttained +
				", currentAccuracy=" + currentAccuracy +
				", promptsUsed=" + promptsUsed +
				", asOfMillisSincePrompt=" + asOfMillisSincePrompt +
				", submitted=" + submitted +
				']';
	}
}
