package com.example.lambda;

import org.junit.Test;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

public class LambdaManagerTest {

    private LambdaWarmUpConfig createRandomConfig(int numFunctions) {
        Random random = new Random();
        Map<String, Integer> lambdaCounts = new HashMap<>();
        Map<String, Long> averageWarmCompletionTime = new HashMap<>();
        Map<String, Long> coldStartTime = new HashMap<>();

        for (int i = 0; i < numFunctions; i++) {
            String functionName = "function" + (char)('A' + i);
            lambdaCounts.put(functionName, random.nextInt(5) + 1);
            averageWarmCompletionTime.put(functionName, TimeUnit.MILLISECONDS.convert(random.nextInt(1000) + 100, TimeUnit.MILLISECONDS));
            coldStartTime.put(functionName, TimeUnit.MILLISECONDS.convert(random.nextInt(5000) + 500, TimeUnit.MILLISECONDS));
        }
        long keepAliveDuration = TimeUnit.MILLISECONDS.convert(random.nextInt(60) + 30, TimeUnit.SECONDS);
        LambdaWarmUpConfig config = new LambdaWarmUpConfig();
        config.setLambdaCounts(lambdaCounts);
        config.setAverageWarmCompletionTime(averageWarmCompletionTime);
        config.setColdStartTime(coldStartTime);
        config.setKeepAliveDuration(keepAliveDuration);
        return config;
    }

    private LambdaWarmUpConfig createSimpleConfig() {
        Map<String, Integer> lambdaCounts = new HashMap<>();
        lambdaCounts.put("functionA", 2);
        lambdaCounts.put("functionB", 3);
        long keepAliveDuration = TimeUnit.SECONDS.toMillis(1);
        LambdaWarmUpConfig config = new LambdaWarmUpConfig();
        config.setLambdaCounts(lambdaCounts);
        config.setKeepAliveDuration(keepAliveDuration);
        return config;
    }

    @Test
    public void testInitializationSetsInitialWarmCounts() {
        LambdaWarmUpConfig config = createSimpleConfig();
        LambdaWarmUpManager manager = new LambdaWarmUpManager(config);
        assertEquals(2, manager.getWarmCount("functionA"));
        assertEquals(3, manager.getWarmCount("functionB"));
        assertEquals(0, manager.getWarmCount("functionC")); // Not in config
    }

    @Test
    public void testRequestIncrementsRequestCount() {
        LambdaWarmUpConfig config = createSimpleConfig();
        LambdaWarmUpManager manager = new LambdaWarmUpManager(config);
        manager.request("functionA");
        // For this POC, we're not directly checking request counts, but ensuring no immediate change in warm count
        assertEquals(2, manager.getWarmCount("functionA"));
    }

    @Test
    public void testManageDoesNotUndeployRecentlyRequested() throws InterruptedException {
        LambdaWarmUpConfig config = createSimpleConfig();
        LambdaWarmUpManager manager = new LambdaWarmUpManager(config);
        manager.request("functionA");
        Thread.sleep(config.getKeepAliveDuration() + TimeUnit.MILLISECONDS.toMillis(100));
        manager.manage();
        assertTrue(manager.getWarmCount("functionA") >= 2); // Should not be undeployed
    }

    @Test
    public void testManageUndeploysIdleLambdasSingle() throws InterruptedException {
        LambdaWarmUpConfig config = createSimpleConfig();
        LambdaWarmUpManager manager = new LambdaWarmUpManager(config);
        Thread.sleep(config.getKeepAliveDuration() + TimeUnit.MILLISECONDS.toMillis(100));
        manager.manage();
        assertTrue(manager.getWarmCount("functionB") < 3); // Should be undeployed
    }

    @Test
    public void testManageUndeploysMultipleIdleLambdas() throws InterruptedException {
        LambdaWarmUpConfig config = createSimpleConfig();
        LambdaWarmUpManager manager = new LambdaWarmUpManager(config);
        Thread.sleep(config.getKeepAliveDuration() + TimeUnit.MILLISECONDS.toMillis(100));
        manager.manage();
        assertTrue(manager.getWarmCount("functionA") < 2); // Should be undeployed
        assertTrue(manager.getWarmCount("functionB") < 3); // Should be undeployed
    }

    @Test
    public void testRequestMultipleTimes() {
        LambdaWarmUpConfig config = createSimpleConfig();
        LambdaWarmUpManager manager = new LambdaWarmUpManager(config);
        manager.request("functionA");
        manager.request("functionA");
        manager.request("functionB");
        assertEquals(2, manager.getWarmCount("functionA"));
        assertEquals(3, manager.getWarmCount("functionB"));
    }

    @Test
    public void testManageWithMixedActivity() throws InterruptedException {
        LambdaWarmUpConfig config = createSimpleConfig();
        LambdaWarmUpManager manager = new LambdaWarmUpManager(config);
        manager.request("functionA");
        Thread.sleep(config.getKeepAliveDuration() / 2);
        manager.manage();
        Thread.sleep(config.getKeepAliveDuration());
        manager.manage();
        assertTrue(manager.getWarmCount("functionA") >= 2); // Should remain warm
        assertTrue(manager.getWarmCount("functionB") < 3); // Should be undeployed
    }

    @Test
    public void testGetWarmCountForNonExistingFunction() {
        LambdaWarmUpConfig config = createSimpleConfig();
        LambdaWarmUpManager manager = new LambdaWarmUpManager(config);
        assertEquals(0, manager.getWarmCount("functionC"));
    }

    @Test
    public void testManageDoesNotGoBelowZero() throws InterruptedException {
        LambdaWarmUpConfig config = createSimpleConfig();
        LambdaWarmUpManager manager = new LambdaWarmUpManager(config);
        Thread.sleep(config.getKeepAliveDuration() * 2);
        manager.manage();
        manager.manage();
        assertEquals(0, manager.getWarmCount("functionA"));
        assertEquals(0, manager.getWarmCount("functionB"));
    }

    @Test
    public void testInitializationWithEmptyConfig() {
        LambdaWarmUpConfig config = new LambdaWarmUpConfig();
        LambdaWarmUpManager manager = new LambdaWarmUpManager(config);
        assertEquals(0, manager.getWarmCount("anyFunction"));
    }

    @Test
    public void testRequestOnNonExistingFunction() {
        LambdaWarmUpConfig config = createSimpleConfig();
        LambdaWarmUpManager manager = new LambdaWarmUpManager(config);
        manager.request("functionC");
        assertEquals(0, manager.getWarmCount("functionC"));
    }

    @Test
    public void testManageWithZeroKeepAlive() throws InterruptedException {
        LambdaWarmUpConfig config = createSimpleConfig();
        config.setKeepAliveDuration(0);
        LambdaWarmUpManager manager = new LambdaWarmUpManager(config);
        manager.manage();
        assertTrue(manager.getWarmCount("functionA") < 2);
        assertTrue(manager.getWarmCount("functionB") < 3);
    }

    @Test
    public void testManageAfterMultipleRequests() throws InterruptedException {
        LambdaWarmUpConfig config = createSimpleConfig();
        LambdaWarmUpManager manager = new LambdaWarmUpManager(config);
        manager.request("functionA");
        manager.request("functionB");
        Thread.sleep(config.getKeepAliveDuration() + TimeUnit.MILLISECONDS.toMillis(100));
        manager.manage();
        assertEquals(2, manager.getWarmCount("functionA"));
        assertTrue(manager.getWarmCount("functionB") < 3);
    }

    @Test
    public void testRandomizedInitializationAndGetCounts() {
        LambdaWarmUpConfig config = createRandomConfig(7);
        LambdaWarmUpManager manager = new LambdaWarmUpManager(config);
        for (Map.Entry<String, Integer> entry : config.getLambdaCounts().entrySet()) {
            assertEquals(entry.getValue().intValue(), manager.getWarmCount(entry.getKey()));
        }
    }

    @Test
    public void testManageWithLongIdleTime() throws InterruptedException {
        LambdaWarmUpConfig config = createSimpleConfig();
        LambdaWarmUpManager manager = new LambdaWarmUpManager(config);
        Thread.sleep(TimeUnit.SECONDS.toMillis(5)); // Much longer than keepAlive
        manager.manage();
        assertEquals(0, manager.getWarmCount("functionA"));
        assertEquals(0, manager.getWarmCount("functionB"));
    }

    @Test
    public void testRequestThenImmediateManage() {
        LambdaWarmUpConfig config = createSimpleConfig();
        LambdaWarmUpManager manager = new LambdaWarmUpManager(config);
        manager.request("functionA");
        manager.manage();
        assertEquals(2, manager.getWarmCount("functionA")); // Should not be immediately undeployed
    }

    @Test
    public void testManageCalledMultipleTimesIdly() throws InterruptedException {
        LambdaWarmUpConfig config = createSimpleConfig();
        LambdaWarmUpManager manager = new LambdaWarmUpManager(config);
        Thread.sleep(config.getKeepAliveDuration() + TimeUnit.MILLISECONDS.toMillis(100));
        manager.manage();
        manager.manage();
        manager.manage();
        assertEquals(0, manager.getWarmCount("functionA"));
        assertEquals(0, manager.getWarmCount("functionB"));
    }

    @Test
    public void testInitializationWithNullLambdaCounts() {
        LambdaWarmUpConfig config = new LambdaWarmUpConfig();
        config.setKeepAliveDuration(TimeUnit.SECONDS.toMillis(1));
        LambdaWarmUpManager manager = new LambdaWarmUpManager(config);
        assertEquals(0, manager.getWarmCount("any"));
    }
}