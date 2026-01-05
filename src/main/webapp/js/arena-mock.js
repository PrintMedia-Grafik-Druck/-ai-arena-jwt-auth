/**
 * Arena Mock Data System
 * Provides mock data for testing UI without backend
 * All functions remain active for demo/testing purposes
 */

// ============================================
// Mock Configuration
// ============================================
export const MOCK_CONFIG = {
    enabled: true, // Set to false to disable mock
    simulateDelay: true,
    delayMs: 800
};

// ============================================
// Mock Arena State
// ============================================
export const mockArenaState = {
    score: 308898,
    asOfMillisSinceStart: 350000,
    asOfMillisSincePrompt: 1500,
    cMaxProblemSpeed: 3000,
    cMaxPromptSpeed: 180,
    cMaxPrompts: 5,
    promptsUsed: 3,
    currentAccuracy: 10,
    cAccuracyBonus: 50
};

// ============================================
// Mock Problem Metadata
// ============================================
export const mockProblemMetadata = {
    problemName: "Keep Lambdas Warm",
    problemStatement: `Keep Lambdas Warm

Your task is to prompt Gemini to generate Java code for a class that keeps lambdas warm.

The class should:
- Implement a LambdaWarmUpManager that takes a LambdaWarmUp object in its constructor
- The manager should contain a method 'doWarmCountDown(String functionName)' that returns the current number of warm instances for the given lambda function
- Maintain proper tracking of warm instances for each lambda function`,
    srcFolder: "/path/to/problem",
    targetPaths: {
        "LambdaWarmUpManager.java": "src/main/java/com/example/lambda/LambdaWarmUpManager.java"
    },
    testCommand: "mvn clean test"
};

// ============================================
// Mock File System Structure
// ============================================
export const mockFileSystem = [
    {
        name: "com.example.algorithms",
        type: "folder",
        children: [
            { name: "AlgorithmRestartLongName.java", type: "file" },
            {
                name: "TEST-com.example.algorithms",
                type: "folder",
                children: [
                    { name: "AlgorithmRestartLongNameTest.java", type: "file" }
                ]
            }
        ]
    },
    {
        name: "src",
        type: "folder",
        children: [
            {
                name: "test",
                type: "folder",
                children: [
                    {
                        name: "java",
                        type: "folder",
                        children: [
                            {
                                name: "com",
                                type: "folder",
                                children: [
                                    {
                                        name: "example",
                                        type: "folder",
                                        children: [
                                            {
                                                name: "algorithms",
                                                type: "folder",
                                                children: [
                                                    { name: "AlgorithmRiddlesTest.java", type: "file" }
                                                ]
                                            }
                                        ]
                                    }
                                ]
                            }
                        ]
                    }
                ]
            }
        ]
    }
];

// ============================================
// Mock File Contents
// ============================================
export const mockFileContents = {
    'AlgorithmRestartLongName.java': `package com.example.algorithms;

public class AlgorithmRestartLongName {
    private int restartCount = 0;
    
    public void restart() {
        restartCount++;
        System.out.println("Restarting... Count: " + restartCount);
    }
    
    public int getRestartCount() {
        return restartCount;
    }
}`,
    'AlgorithmRestartLongNameTest.java': `package com.example.algorithms;

import org.junit.Test;
import static org.junit.Assert.*;

public class AlgorithmRestartLongNameTest {
    @Test
    public void testRestart() {
        AlgorithmRestartLongName algorithm = new AlgorithmRestartLongName();
        algorithm.restart();
        assertEquals(1, algorithm.getRestartCount());
    }
}`,
    'AlgorithmRiddles.java': `public class AlgorithmRiddles {
    private String[] riddles = {"riddle1", "riddle2"};
    public String getRiddle(int index) { return riddles[index]; } 
}`,
    'AlgorithmRiddlesTest.java': `package com.example.algorithms;

import org.junit.Test;
import static org.junit.Assert.*;

public class AlgorithmRiddlesTest {
    @Test
    public void testGetRiddle() {
        AlgorithmRiddles riddles = new AlgorithmRiddles();
        assertEquals("riddle1", riddles.getRiddle(0));
    }
}`
};

// ============================================
// Mock Gemini API (Direct call for testing)
// ============================================
export async function callMockGeminiAPI(prompt, systemInstruction = "You are a helpful coding assistant.") {
    return generateMockGeminiResponse(prompt);
}

// ============================================
// Generate Mock Gemini Response
// ============================================
export function generateMockGeminiResponse(prompt) {
    // Simulate a response based on prompt keywords
    const fileName = prompt.toLowerCase().includes('lambda')
        ? 'LambdaWarmUpManager.java'
        : 'Generated.java';

    return JSON.stringify({
        files: [{
            name: fileName,
            content: `// Generated based on prompt: ${prompt.substring(0, 50)}...
public class ${fileName.replace('.java', '')} {
    // TODO: Implement based on requirements
    public void execute() {
        System.out.println("Executing...");
    }
}`
        }]
    });
}

// ============================================
// Mock Build Output Generator
// ============================================
export function generateMockBuildOutput(passRate = 0.7) {
    const totalTests = 10;
    const passedTests = Math.floor(totalTests * passRate);
    const failedTests = totalTests - passedTests;
    const duration = (Math.random() * 2 + 0.5).toFixed(3);
    const timestamp = new Date().toISOString();

    let output = `[INFO] Scanning for projects...
[INFO] 
[INFO] ----------------< com.example:algorithm-challenge >----------------
[INFO] Building algorithm-challenge 1.0-SNAPSHOT
[INFO] --------------------------------[ jar ]---------------------------------
[INFO] 
[INFO] --- maven-resources-plugin:3.0.2:resources (default-resources) @ algorithm-challenge ---
[INFO] Using 'UTF-8' encoding to copy filtered resources.
[INFO] 
[INFO] --- maven-compiler-plugin:3.8.0:compile (default-compile) @ algorithm-challenge ---
[INFO] Changes detected - recompiling the module!
[INFO] Compiling 1 source file to /target/classes
[INFO] 
[INFO] --- maven-compiler-plugin:3.8.0:testCompile (default-testCompile) @ algorithm-challenge ---
[INFO] Changes detected - recompiling the module!
[INFO] Compiling 1 source file to /target/test-classes
[INFO] 
[INFO] --- maven-surefire-plugin:2.22.1:test (default-test) @ algorithm-challenge ---
[INFO] 
[INFO] -------------------------------------------------------
[INFO]  T E S T S
[INFO] -------------------------------------------------------
[INFO] Running com.example.algorithms.AlgorithmTest
`;

    if (failedTests > 0) {
        output += `[ERROR] Tests run: ${totalTests}, Failures: ${failedTests}, Errors: 0, Skipped: 0, Time elapsed: ${duration} s <<< FAILURE! - in com.example.algorithms.AlgorithmTest
[INFO] 
[INFO] Results:
[INFO] 
[ERROR] Failures: 
[ERROR]   AlgorithmTest.testCase${Math.floor(Math.random() * 5)}:24 expected:<[expected_value]> but was:<[actual_value]>
[INFO] 
[ERROR] Tests run: ${totalTests}, Failures: ${failedTests}, Errors: 0, Skipped: 0
[INFO] 
[INFO] ------------------------------------------------------------------------
[INFO] BUILD FAILURE
[INFO] ------------------------------------------------------------------------
`;
    } else {
        output += `[INFO] Tests run: ${totalTests}, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: ${duration} s - in com.example.algorithms.AlgorithmTest
[INFO] 
[INFO] Results:
[INFO] 
[INFO] Tests run: ${totalTests}, Failures: 0, Errors: 0, Skipped: 0
[INFO] 
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
`;
    }

    output += `[INFO] Total time:  ${(parseFloat(duration) + 2.5).toFixed(3)} s
[INFO] Finished at: ${timestamp}
[INFO] ------------------------------------------------------------------------
`;

    return {
        output,
        totalTests,
        passedTests,
        failedTests,
        accuracy: Math.floor((passedTests / totalTests) * 100)
    };
}

// ============================================
// Mock Timer Simulation
// ============================================
export function createMockTimer(arenaState, onTick) {
    return setInterval(() => {
        if (arenaState) {
            arenaState.asOfMillisSinceStart += 1000;
            arenaState.asOfMillisSincePrompt += 1000;
            if (onTick) onTick(arenaState);
        }
    }, 1000);
}

// ============================================
// Debug Panel Functions (for testing)
// ============================================
export const debugActions = {
    // Simulate prompt usage
    usePrompt: (arenaState) => {
        if (arenaState && arenaState.promptsUsed < arenaState.cMaxPrompts) {
            arenaState.promptsUsed++;
            arenaState.asOfMillisSincePrompt = 0;
        }
        return arenaState;
    },

    // Simulate test with specific pass rate
    runTest: (arenaState, passRate) => {
        if (arenaState) {
            arenaState.currentAccuracy = Math.floor(passRate * 100);
        }
        return arenaState;
    },

    // Reset timer
    resetPromptTimer: (arenaState) => {
        if (arenaState) {
            arenaState.asOfMillisSincePrompt = 0;
        }
        return arenaState;
    },

    // Add score
    addScore: (arenaState, points) => {
        if (arenaState) {
            arenaState.score += points;
        }
        return arenaState;
    },

    // Simulate contest end
    endContest: (arenaState) => {
        if (arenaState) {
            arenaState.asOfMillisSinceStart = arenaState.cMaxProblemSpeed * 1000;
        }
        return arenaState;
    }
};

// ============================================
// Helper: Get mock file content
// ============================================
export function getMockFileContent(fileName) {
    return mockFileContents[fileName] || `// ${fileName}
// Content will be loaded from API in production
public class Placeholder {
    // File content goes here
}`;
}

// ============================================
// Helper: Simulate API delay
// ============================================
export async function simulateDelay(ms = MOCK_CONFIG.delayMs) {
    if (MOCK_CONFIG.simulateDelay) {
        await new Promise(resolve => setTimeout(resolve, ms));
    }
}
