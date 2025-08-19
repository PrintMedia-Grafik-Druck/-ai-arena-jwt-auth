package com.terra.vibe.arena.persistence;

import com.terra.vibe.arena.pojo.ProblemMetadata;
import java.io.IOException;

public class ProblemMetadataPersistence {

	private String root = null;
	private StateHandler handler = null;
	
	public ProblemMetadataPersistence(String root) {
		this.root = root;
		handler = new StateHandler(root);
	}
	
	public void saveProblemMetadata(ProblemMetadata pm) throws IOException {
		handler.writePojo(root + "/problem.json", pm);
	}
	
	public ProblemMetadata loadProblemMetadata() throws IOException {
		return handler.readPojo(root + "/problem.json", ProblemMetadata.class);
	}
}
