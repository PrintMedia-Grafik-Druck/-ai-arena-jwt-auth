package com.terra.vibe.arena.api;

import java.io.IOException;
import java.util.List;

import com.terra.vibe.arena.persistence.Persistence;
import com.terra.vibe.arena.pojo.ArenaState;
import com.terra.vibe.arena.pojo.PermanentState;
import com.terra.vibe.arena.pojo.ProblemMetadata;
import com.terra.vibe.arena.pojo.ProblemState;
import com.terra.vibe.arena.pojo.transport.AIReply;
import com.terra.vibe.arena.pojo.transport.Bonus;
import com.terra.vibe.arena.pojo.transport.PromptResponse;
import com.terra.vibe.arena.pojo.transport.SubmitResponse;
import com.terra.vibe.arena.pojo.transport.TestResponse;

public class ContestantAPI {

	private String root;
	private ArenaState config;
	private String contestId;
	AdminAPI admin;
	
	public ContestantAPI(AdminAPI a, String root, String contestId, ArenaState config) {
		this.root = root;
		this.config = config;
		this.contestId = contestId;
		admin = a;
	}

	private ArenaState getUntouchedTimeBasedArenaState() throws IOException {
		ArenaState result = new ArenaState();
		result.cAccuracyBonus = config.cAccuracyBonus;
		result.cMaxProblemSpeed = config.cMaxProblemSpeed;
		result.cMaxPrompts = config.cMaxPrompts;
		result.cMaxPromptSpeed = config.cMaxPromptSpeed;
		result.asOfMillisSinceStart = System.currentTimeMillis() - admin.getContestState(contestId).startTimeMillis;
		result.asOfMillisSincePrompt = result.asOfMillisSinceStart;
		result.currentAccuracy = 0;
		result.maxAccuracyAttained = 0;
		result.promptsUsed = 0;
		result.score = 0;
		result.submitted = false;
		return result;
	}
	
	public ArenaState getArenaState(String userId) throws IOException {
		Persistence p = Persistence.getInstance(root);
		ArenaState curr = p.ap.loadArenaState(userId);
		if (curr.cMaxPrompts == 0) {
			curr = getUntouchedTimeBasedArenaState();
			p.ap.saveArenaState(userId, curr);
		}
		return curr;
	}
	
	public ProblemMetadata getProblemMetadata() {
		return null;
		// add problem metadata to admin
	}
	
	public ProblemState getProblemState(String userId) throws IOException {
		Persistence p = Persistence.getInstance(root);
		ProblemState curr = p.prp.loadProblemState(userId);
		return curr;
	}
	
	public PermanentState getPermanentState(String userId) throws IOException {
		Persistence p = Persistence.getInstance(root);
		PermanentState curr = p.pep.loadPermanentState(userId);
		return curr;
	}
	
	public PromptResponse prompt(String userId, String prompt) throws IOException {
		long time = System.currentTimeMillis();
		PromptResponse result = new PromptResponse();
		result.reply = new AIReply(); // todo call gemini
		List<Bonus> bonuses = null; // todo calcPromptBonuses(time);
		// todo applyPromptToArenaState(bonuses, time);
		result.arenaState = getArenaState(userId);
		result.bonuses = bonuses;
		return result;
	}
	
	public TestResponse test(String userId, AIReply aiReply) throws IOException {
		long time = System.currentTimeMillis();
		TestResponse result = new TestResponse();
		ProblemMetadata pm = getProblemMetadata();
		result.output = pm.tester.performTest(userId, contestId, aiReply);
		List<Bonus> bonuses = null; // todo calcPromptBonuses(time);
		// todo applyTestToArenaState(bonuses, time);
		result.arenaState = getArenaState(userId);
		result.problemState = getProblemState(userId);
		result.bonuses = bonuses;
		return result;		
	}
	
	public SubmitResponse submit(String userId) throws IOException {
		// submits most recent test
		long time = System.currentTimeMillis();
		SubmitResponse result = new SubmitResponse();
		List<Bonus> bonuses = null; // todo calcPromptBonuses(time);
		// todo applyTestToArenaState(bonuses, time);
		result.arenaState = getArenaState(userId);
		result.problemState = getProblemState(userId);
		result.permanentState = getPermanentState(userId);
		// complete
		result.bonuses = bonuses;
		return result;
	}	
}
