package com.example.lambda;

import java.util.Map;

public class LambdaWarmUpConfig {
    private Map<String, Integer> lambdaCounts; // Function name -> desired warm instances
    private Map<String, Long> averageWarmCompletionTime; // Function name -> average warm completion time in milliseconds
    private Map<String, Long> coldStartTime; // Function name -> cold start time in milliseconds
    private long keepAliveDuration; // How long to keep warm instances alive in milliseconds

    // Constructors, Getters, and Setters
    public LambdaWarmUpConfig() {}

    public Map<String, Integer> getLambdaCounts() { return lambdaCounts; }
    public void setLambdaCounts(Map<String, Integer> lambdaCounts) { this.lambdaCounts = lambdaCounts; }

    public Map<String, Long> getAverageWarmCompletionTime() { return averageWarmCompletionTime; }
    public void setAverageWarmCompletionTime(Map<String, Long> averageWarmCompletionTime) { this.averageWarmCompletionTime = averageWarmCompletionTime; }

    public Map<String, Long> getColdStartTime() { return coldStartTime; }
    public void setColdStartTime(Map<String, Long> coldStartTime) { this.coldStartTime = coldStartTime; }

    public long getKeepAliveDuration() { return keepAliveDuration; }
    public void setKeepAliveDuration(long keepAliveDuration) { this.keepAliveDuration = keepAliveDuration; }
}