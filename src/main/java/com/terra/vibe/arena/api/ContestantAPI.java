package com.terra.vibe.arena.api;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Hashtable;

import com.terra.vibe.arena.gemini.GeminiService;
import com.terra.vibe.arena.persistence.Persistence;
import com.terra.vibe.arena.pojo.ArenaState;
import com.terra.vibe.arena.pojo.PermanentState;
import com.terra.vibe.arena.pojo.ProblemMetadata;
import com.terra.vibe.arena.pojo.ProblemState;
import com.terra.vibe.arena.pojo.Submission;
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

	public ArenaState getUntouchedTimeBasedArenaState() throws IOException {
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
	
	public ProblemState getUntouchedTimeBasedProblemState() throws IOException {
		ProblemState result = new ProblemState();
		result.complete = false;
		result.submissions = new ArrayList<>();
		return result;
	}

	public PermanentState getUntouchedTimeBasedPermanentState() throws IOException {
		PermanentState result = new PermanentState();
		result.complete = false;
		result.finalScore = 0;
		result.numPrompts = 0;
		result.numSubmissions = 0;
		result.totalTime = 0;
		return result;
	}
	
	public ArenaState getArenaState(String userId) throws IOException {
		Persistence p = Persistence.getInstance(root);
		ArenaState curr = p.ap.loadArenaState(userId, contestId);
		if (curr == null || curr.cMaxPrompts == 0) {
			curr = getUntouchedTimeBasedArenaState();
			p.ap.saveArenaState(userId, contestId, curr);
		}
		return curr;
	}
	
	private void saveArenaState(String userId, ArenaState as) throws IOException {
		// validate state
		Persistence p = Persistence.getInstance(root);
		p.ap.saveArenaState(userId, contestId, as);
	}
	
	public ProblemState getProblemState(String userId) throws IOException {
		Persistence p = Persistence.getInstance(root);
		ProblemState curr = p.prp.loadProblemState(userId, contestId);
		return curr;
	}
	
	private void saveProblemState(String userId, ProblemState ps) throws IOException {
		// validate state
		Persistence p = Persistence.getInstance(root);
		p.prp.saveProblemState(userId, contestId, ps);
	}

	public PermanentState getPermanentState(String userId) throws IOException {
		Persistence p = Persistence.getInstance(root);
		PermanentState curr = p.pep.loadPermanentState(userId, contestId);
		return curr;
	}

	private void savePermanentState(String userId, PermanentState ps) throws IOException {
		// validate state
		Persistence p = Persistence.getInstance(root);
		p.pep.savePermanentState(userId, contestId, ps);
	}

	public PromptResponse prompt(String userId, String prompt) throws IOException, InterruptedException {
		long time = System.currentTimeMillis();
		PromptResponse result = new PromptResponse();
		AIReply air = new GeminiService().generateAIReply(prompt, admin.getContestState(contestId).problemMetadata);
		applyPromptToStateAndGetBonuses(userId, air, time, result);
		return result;
	}

	public TestResponse test(String userId, AIReply aiReply) throws IOException {
		long time = System.currentTimeMillis();
		TestResponse result = new TestResponse();
		ProblemMetadata pm = admin.getContestState(contestId).problemMetadata;
		applyTestToStateAndGetBonuses(userId, pm, aiReply, time, result);
		return result;		
	}

	public SubmitResponse submit(String userId) throws IOException {
		long time = System.currentTimeMillis();
		SubmitResponse result = new SubmitResponse();
		applySubmitToStateAndGetBonuses(userId, time, result);
		return result;
	}	

	private void applySubmitToStateAndGetBonuses(String userId, long time, SubmitResponse sr) throws IOException {
		// initial business logic
		sr.bonuses = new ArrayList<Bonus>();
		sr.arenaState = getArenaState(userId);
		sr.problemState = getProblemState(userId);
		sr.permanentState = getPermanentState(userId);
		// update arena state
		long diff = time - sr.arenaState.timestamp;
		long bonusTime = diff + sr.arenaState.asOfMillisSincePrompt;
		if (bonusTime < sr.arenaState.cMaxProblemSpeed * 1000) {
			Bonus bonus = new Bonus();
			bonus.bonusName = "Speedy Solution";
			bonus.bonusPoints = (int) (sr.arenaState.cMaxProblemSpeed * 1000 - bonusTime);
			sr.bonuses.add(bonus);
		}
		int points = 0;
		for (Bonus b : sr.bonuses) {
			points += b.bonusPoints;
		}
		sr.arenaState.asOfMillisSincePrompt = 0;
		sr.arenaState.asOfMillisSinceStart += diff;
		sr.arenaState.timestamp = time;
		sr.arenaState.score += points;
		// update problem state
		sr.problemState.complete = true;
		// update permanent state
		sr.permanentState.numPrompts = sr.arenaState.promptsUsed;
		sr.permanentState.numSubmissions = sr.problemState.submissions.size();
		sr.permanentState.totalTime = sr.arenaState.asOfMillisSinceStart;
		sr.permanentState.finalScore = sr.arenaState.score;
		sr.permanentState.complete = true;
		saveArenaState(userId, sr.arenaState);
		saveProblemState(userId, sr.problemState);
		savePermanentState(userId, sr.permanentState);
	}
	
	private void applyPromptToStateAndGetBonuses(String userId, AIReply aiReply, long time, PromptResponse pr) throws IOException {
		// initial business logic
		pr.arenaState = getArenaState(userId);
		pr.bonuses = new ArrayList<Bonus>();
		pr.reply = aiReply;
		long diff = time - pr.arenaState.timestamp;
		long bonusTime = diff + pr.arenaState.asOfMillisSincePrompt;
		if (bonusTime < pr.arenaState.cMaxPromptSpeed * 1000) {
			Bonus bonus = new Bonus();
			bonus.bonusName = "Speedy Prompting";
			bonus.bonusPoints = (int) (pr.arenaState.cMaxPromptSpeed * 1000 - bonusTime);
			pr.bonuses.add(bonus);
		}
		int points = 0;
		for (Bonus b : pr.bonuses) {
			points += b.bonusPoints;
		}
		pr.arenaState.asOfMillisSincePrompt = 0;
		pr.arenaState.asOfMillisSinceStart += diff;
		pr.arenaState.timestamp = time;
		pr.arenaState.promptsUsed++;
		pr.arenaState.score += points;
		saveArenaState(userId, pr.arenaState);
	}

	private void applyTestToStateAndGetBonuses(String userId, ProblemMetadata pm, AIReply aiReply, long time, TestResponse tr) throws IOException {
		// initial business logic
		tr.bonuses = new ArrayList<Bonus>();
		tr.arenaState = getArenaState(userId);
		tr.problemState = getProblemState(userId);
		tr.output = pm.tester.performTest(userId, contestId, aiReply);
		// update arena state
		long diff = time - tr.arenaState.timestamp;
		Bonus bonus = new Bonus();
		bonus.bonusName = "Test Bonus";
		bonus.bonusPoints = 50;
		tr.bonuses.add(bonus);
		int points = 0;
		for (Bonus b : tr.bonuses) {
			points += b.bonusPoints;
		}
		tr.arenaState.asOfMillisSincePrompt += diff;
		tr.arenaState.asOfMillisSinceStart += diff;
		tr.arenaState.timestamp = time;
		tr.arenaState.score += points;
		// update problem state
		Submission s = new Submission();
		s.testsPassed = tr.output.testsPassed;
		s.testsFailed = tr.output.testsFailed;
		s.submissionFiles = new Hashtable<>();
		for (String key : aiReply.artifacts.keySet()) {
			if (!"reply".equalsIgnoreCase(key)) {
				s.submissionFiles.put(key, "file");
			}
		}
		s.timeToSubmitInMillis = tr.arenaState.asOfMillisSinceStart;
		if (tr.problemState.submissions == null) tr.problemState.submissions = new ArrayList<Submission>();
		tr.problemState.submissions.add(s);
		tr.problemState.complete = false;
		saveArenaState(userId, tr.arenaState);
		saveProblemState(userId, tr.problemState);
	}
}
