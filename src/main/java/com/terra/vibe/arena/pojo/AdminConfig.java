package com.terra.vibe.arena.pojo;

import java.util.Hashtable;

/**
 * POJO representing admin configuration loaded from properties file.
 */
public class AdminConfig {
    public String problemSourceDirectory;
    public String testCommand;
    public String problemName;
    public String problemDescription;
    public Hashtable<String, String> targetPaths;
    public String apiBaseUrl;

    public AdminConfig() {
        this.targetPaths = new Hashtable<>();
    }
}
