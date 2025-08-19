package com.terra.vibe.arena.pojo;

import java.util.Hashtable;

import com.terra.vibe.arena.tester.Tester;

public class ProblemMetadata {
	public String srcFolder;
	public String problemName;
	public String problemStatement;
	public Hashtable<String, String> targetPaths;
	public String testCommand;
	public Tester tester;
}
