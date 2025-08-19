package com.terra.vibe.arena.persistence;

import java.util.Hashtable;

public class Persistence {
	public ArenaPersistence ap;
	public ProblemPersistence prp;
	public PermanentPersistence pep;
	public ContestPersistence cp;
	
	private static Hashtable<String, Persistence> instances = new Hashtable<>();
	
	public synchronized static Persistence getInstance(String root) {
		if (!instances.containsKey(root)) {
			Persistence instance = new Persistence(root);
			instances.put(root, instance);
		}
		return instances.get(root);
	}
	
	private Persistence(String root) {
		ap = new ArenaPersistence(root);
		prp = new ProblemPersistence(root);
		pep = new PermanentPersistence(root);
		cp = new ContestPersistence(root);
	}
}
