/**
 * Status Bar Mock System for Testing
 * ===================================
 * This module provides mock functionality for testing the arena status bars
 * without requiring a backend connection.
 * 
 * IMPORTANT: This mock is DISABLED when USE_FALLBACK is false (using real backend).
 * 
 * Features:
 * - Mock contest timer progression
 * - Mock prompt usage (decrement prompts)
 * - Mock prompt speed timer
 * - Mock test results with various pass rates
 * - Debug panel with buttons to trigger different states
 */

import { USE_FALLBACK } from './globals.js';

// ============================================
// Check if mock should be enabled
// ============================================
// When USE_FALLBACK is false, we're using real backend data,
// so the mock should NOT run or it will overwrite real values!
const MOCK_ENABLED = USE_FALLBACK;

if (!MOCK_ENABLED) {
    console.log('[StatusBarMock] DISABLED - using real backend data (USE_FALLBACK=false)');
}

// ============================================
// Mock State Configuration
// ============================================

// Set to true to show debug panel on page load, false to hide
const DEBUG_PANEL_ENABLED = MOCK_ENABLED && true;

const STATUS_BAR_CONFIG = {
    totalTime: 3000,        // 3000 seconds (50 minutes)
    totalPrompts: 10,       // Maximum prompts allowed
    maxPromptSpeed: 180,    // 180 seconds per prompt
    maxScore: 1000000       // Maximum possible score
};

// Current mock state
const mockState = {
    timeElapsed: 0,
    promptsUsed: 0,
    promptSpeed: 0,
    currentAccuracy: 0,
    currentScore: 0,
    timerInterval: null,
    promptTimerInterval: null
};

// ============================================
// DOM Element References
// ============================================
function getStatusElements() {
    return {
        // Progress bars
        timeProgress: document.getElementById('timeProgress'),
        promptsProgress: document.getElementById('promptsProgress'),
        speedProgress: document.getElementById('speedProgress'),
        accuracyProgress: document.getElementById('accuracyProgress'),
        // Values
        timeValue: document.getElementById('timeValue'),
        promptsValue: document.getElementById('promptsValue'),
        speedValue: document.getElementById('speedValue'),
        accuracyValue: document.getElementById('accuracyValue'),
        currentScore: document.getElementById('currentScore')
    };
}

// ============================================
// Color Helper Functions
// ============================================
function getProgressColor(percent, isAccuracy = false) {
    if (isAccuracy) {
        // For accuracy: high is good
        if (percent >= 90) return 'green';
        if (percent >= 50) return 'yellow';
        return 'red';
    } else {
        // For time/prompts: high remaining is good
        if (percent > 50) return 'green';
        if (percent > 15) return 'yellow';
        return 'red';
    }
}

// ============================================
// Status Bar Update Functions
// ============================================
function updateTimeDisplay() {
    const elements = getStatusElements();
    const maxTime = STATUS_BAR_CONFIG.totalTime;
    const timeRemaining = maxTime - mockState.timeElapsed;
    const percent = Math.max((timeRemaining / maxTime) * 100, 0);

    if (elements.timeProgress) {
        elements.timeProgress.style.width = `${percent}%`;
        elements.timeProgress.className = `progress-bar ${getProgressColor(percent)}`;
    }
    if (elements.timeValue) {
        elements.timeValue.innerHTML = `${Math.max(Math.floor(timeRemaining), 0)} s <span class="text-muted">/ ${maxTime} s</span>`;
    }
}

function updatePromptsDisplay() {
    const elements = getStatusElements();
    const maxPrompts = STATUS_BAR_CONFIG.totalPrompts;
    const promptsLeft = maxPrompts - mockState.promptsUsed;
    const percent = (promptsLeft / maxPrompts) * 100;

    if (elements.promptsProgress) {
        elements.promptsProgress.style.width = `${percent}%`;
        elements.promptsProgress.className = `progress-bar ${getProgressColor(percent)}`;
    }
    if (elements.promptsValue) {
        elements.promptsValue.innerHTML = `${promptsLeft} <span class="text-muted">/ ${maxPrompts}</span>`;
    }

    // Disable Generate button when out of prompts
    const generateBtn = document.getElementById('generateBtn');
    if (generateBtn) {
        if (promptsLeft <= 0) {
            generateBtn.disabled = true;
            generateBtn.title = 'No prompts remaining';
        } else {
            generateBtn.disabled = false;
            generateBtn.title = '';
        }
    }
}

function updatePromptSpeedDisplay() {
    const elements = getStatusElements();
    const maxSpeed = STATUS_BAR_CONFIG.maxPromptSpeed;
    const speedRemaining = maxSpeed - mockState.promptSpeed;
    const percent = Math.max((speedRemaining / maxSpeed) * 100, 0);

    if (elements.speedProgress) {
        elements.speedProgress.style.width = `${percent}%`;
        elements.speedProgress.className = `progress-bar ${getProgressColor(percent)}`;
    }
    if (elements.speedValue) {
        elements.speedValue.textContent = `${Math.max(speedRemaining, 0).toFixed(1)} s`;
    }
}

function updateAccuracyDisplay() {
    const elements = getStatusElements();

    if (elements.accuracyProgress) {
        elements.accuracyProgress.style.width = `${mockState.currentAccuracy}%`;
        elements.accuracyProgress.className = `progress-bar ${getProgressColor(mockState.currentAccuracy, true)}`;
    }
    if (elements.accuracyValue) {
        elements.accuracyValue.textContent = `${mockState.currentAccuracy}%`;
    }
}

function updateScoreDisplay() {
    const elements = getStatusElements();

    if (elements.currentScore) {
        elements.currentScore.textContent = `${mockState.currentScore.toLocaleString()} pts`;
    }
}

function updateAllDisplays() {
    updateTimeDisplay();
    updatePromptsDisplay();
    updatePromptSpeedDisplay();
    updateAccuracyDisplay();
    updateScoreDisplay();
}

// ============================================
// Mock Contest Timer
// ============================================
function startContestTimer() {
    if (mockState.timerInterval) {
        clearInterval(mockState.timerInterval);
    }

    console.log('[StatusBarMock] Contest timer started');

    mockState.timerInterval = setInterval(() => {
        mockState.timeElapsed += 1;
        mockState.promptSpeed += 1;

        updateTimeDisplay();
        updatePromptSpeedDisplay();

        // Check for contest end
        if (mockState.timeElapsed >= STATUS_BAR_CONFIG.totalTime) {
            stopContestTimer();
            console.log('[StatusBarMock] Contest time expired!');
        }
    }, 1000);
}

function stopContestTimer() {
    if (mockState.timerInterval) {
        clearInterval(mockState.timerInterval);
        mockState.timerInterval = null;
        console.log('[StatusBarMock] Contest timer stopped');
    }
}

function resetContestTimer() {
    stopContestTimer();
    mockState.timeElapsed = 0;
    updateTimeDisplay();
    console.log('[StatusBarMock] Contest timer reset');
}

// ============================================
// Mock Prompt Usage
// ============================================
function usePrompt() {
    if (mockState.promptsUsed < STATUS_BAR_CONFIG.totalPrompts) {
        mockState.promptsUsed += 1;
        mockState.promptSpeed = 0; // Reset prompt speed timer
        updatePromptsDisplay();
        updatePromptSpeedDisplay();
        console.log(`[StatusBarMock] Prompt used. ${STATUS_BAR_CONFIG.totalPrompts - mockState.promptsUsed} prompts remaining`);
        return true;
    } else {
        console.log('[StatusBarMock] No prompts remaining!');
        return false;
    }
}

function resetPrompts() {
    mockState.promptsUsed = 0;
    mockState.promptSpeed = 0;
    updatePromptsDisplay();
    updatePromptSpeedDisplay();
    console.log('[StatusBarMock] Prompts reset');
}

// ============================================
// Mock Test Results
// ============================================
function runTest(passRate) {
    const accuracy = Math.min(Math.max(Math.floor(passRate), 0), 100);
    mockState.currentAccuracy = accuracy;
    updateAccuracyDisplay();

    // Calculate score based on accuracy
    const baseScore = accuracy * 1000;
    const timeBonus = Math.floor((STATUS_BAR_CONFIG.totalTime - mockState.timeElapsed) * 10);
    const newScore = baseScore + timeBonus;

    mockState.currentScore = Math.max(mockState.currentScore, newScore);
    updateScoreDisplay();

    console.log(`[StatusBarMock] Test run: ${accuracy}% pass rate, Score: ${mockState.currentScore}`);
    return { accuracy, score: mockState.currentScore };
}

function setAccuracy(percentage) {
    mockState.currentAccuracy = Math.min(Math.max(percentage, 0), 100);
    updateAccuracyDisplay();
    console.log(`[StatusBarMock] Accuracy set to ${mockState.currentAccuracy}%`);
}

// ============================================
// Mock Score Functions
// ============================================
function addScore(points) {
    mockState.currentScore += points;
    updateScoreDisplay();
    console.log(`[StatusBarMock] Added ${points} points. Total: ${mockState.currentScore}`);
}

function setScore(score) {
    mockState.currentScore = score;
    updateScoreDisplay();
    console.log(`[StatusBarMock] Score set to ${mockState.currentScore}`);
}

// ============================================
// Quick State Setters for Testing
// ============================================
function setTimeElapsed(seconds) {
    mockState.timeElapsed = Math.min(seconds, STATUS_BAR_CONFIG.totalTime);
    updateTimeDisplay();
    console.log(`[StatusBarMock] Time elapsed set to ${mockState.timeElapsed}s`);
}

function expireTime() {
    mockState.timeElapsed = STATUS_BAR_CONFIG.totalTime;
    stopContestTimer();
    updateTimeDisplay();

    // Trigger actual contest end handling - disable buttons and show banner
    const generateBtn = document.getElementById('generateBtn');
    const testBtn = document.getElementById('testBtn');
    const submitBtn = document.getElementById('submitBtn');
    const promptInput = document.getElementById('promptInput');
    const contestEndBanner = document.getElementById('contestEndBanner');

    if (generateBtn) generateBtn.disabled = true;
    if (testBtn) testBtn.disabled = true;
    if (submitBtn) submitBtn.disabled = true;
    if (promptInput) promptInput.disabled = true;
    if (contestEndBanner) contestEndBanner.classList.add('active');

    console.log('[StatusBarMock] Time expired! Contest ended. Buttons disabled.');
}

function setPromptsUsed(count) {
    mockState.promptsUsed = Math.min(count, STATUS_BAR_CONFIG.totalPrompts);
    updatePromptsDisplay();
    console.log(`[StatusBarMock] Prompts used set to ${mockState.promptsUsed}`);
}

function setPromptSpeed(seconds) {
    mockState.promptSpeed = Math.min(seconds, STATUS_BAR_CONFIG.maxPromptSpeed);
    updatePromptSpeedDisplay();
    console.log(`[StatusBarMock] Prompt speed set to ${mockState.promptSpeed}s`);
}

// ============================================
// Initialize & Reset
// ============================================
function initMock(options = {}) {
    stopContestTimer();

    mockState.timeElapsed = options.timeElapsed ?? 0;
    mockState.promptsUsed = options.promptsUsed ?? 0;
    mockState.promptSpeed = options.promptSpeed ?? 0;
    mockState.currentAccuracy = options.accuracy ?? 0;
    mockState.currentScore = options.score ?? 0;

    updateAllDisplays();

    if (options.autoStart) {
        startContestTimer();
    }

    console.log('[StatusBarMock] Initialized with:', mockState);
}

function resetAll() {
    stopContestTimer();
    mockState.timeElapsed = 0;
    mockState.promptsUsed = 0;
    mockState.promptSpeed = 0;
    mockState.currentAccuracy = 0;
    mockState.currentScore = 0;
    updateAllDisplays();

    // Re-enable buttons and hide contest end banner
    const generateBtn = document.getElementById('generateBtn');
    const testBtn = document.getElementById('testBtn');
    const submitBtn = document.getElementById('submitBtn');
    const promptInput = document.getElementById('promptInput');
    const contestEndBanner = document.getElementById('contestEndBanner');

    if (generateBtn) generateBtn.disabled = false;
    if (testBtn) testBtn.disabled = false;
    if (submitBtn) submitBtn.disabled = false;
    if (promptInput) promptInput.disabled = false;
    if (contestEndBanner) contestEndBanner.classList.remove('active');

    console.log('[StatusBarMock] All states reset. Buttons re-enabled.');
}

// ============================================
// Demo Mode - Automated State Changes
// ============================================
function startDemoMode() {
    console.log('[StatusBarMock] Starting demo mode...');

    initMock({ score: 50000, accuracy: 25 });
    startContestTimer();

    // Simulate prompt usage every 5 seconds
    let demoInterval = setInterval(() => {
        if (mockState.promptsUsed < 5) {
            usePrompt();
            const randomAccuracy = Math.floor(Math.random() * 40) + 60; // 60-100%
            runTest(randomAccuracy);
        } else {
            clearInterval(demoInterval);
            console.log('[StatusBarMock] Demo completed');
        }
    }, 5000);
}

// ============================================
// Debug Panel Creation
// ============================================
function createDebugPanel() {
    // Check if panel already exists
    if (document.getElementById('mockDebugPanel')) {
        document.getElementById('mockDebugPanel').remove();
    }

    const panel = document.createElement('div');
    panel.id = 'mockDebugPanel';
    panel.style.cssText = `
        position: fixed;
        bottom: 20px;
        right: 20px;
        background: #1a1a1a;
        border: 1px solid #333;
        border-radius: 8px;
        padding: 16px;
        z-index: 10000;
        font-size: 12px;
        color: #fff;
        min-width: 200px;
        box-shadow: 0 4px 12px rgba(0,0,0,0.3);
    `;

    panel.innerHTML = `
        <div style="font-weight: bold; margin-bottom: 12px; border-bottom: 1px solid #333; padding-bottom: 8px;">
            Status Bar Mock Panel
            <button onclick="document.getElementById('mockDebugPanel').remove()" 
                style="float: right; background: none; border: none; color: #999; cursor: pointer;">✕</button>
        </div>
        <div style="display: flex; flex-direction: column; gap: 8px;">
            <button onclick="window.statusBarMock.startTimer()" style="padding: 6px 12px; cursor: pointer;">▶️ Start Timer</button>
            <button onclick="window.statusBarMock.stopTimer()" style="padding: 6px 12px; cursor: pointer;">⏸️ Stop Timer</button>
            <button onclick="window.statusBarMock.expireTime()" style="padding: 6px 12px; cursor: pointer;">⏱️ Expire Time (0)</button>
            <button onclick="window.statusBarMock.usePrompt()" style="padding: 6px 12px; cursor: pointer;">💬 Use Prompt</button>
            <button onclick="window.statusBarMock.runTest(75)" style="padding: 6px 12px; cursor: pointer;">🧪 Run Test (75%)</button>
            <button onclick="window.statusBarMock.runTest(100)" style="padding: 6px 12px; cursor: pointer;">✅ Run Test (100%)</button>
            <button onclick="window.statusBarMock.addScore(10000)" style="padding: 6px 12px; cursor: pointer;">➕ Add 10K Score</button>
            <button onclick="window.statusBarMock.demo()" style="padding: 6px 12px; cursor: pointer;">🎬 Demo Mode</button>
            <button onclick="window.statusBarMock.reset()" style="padding: 6px 12px; cursor: pointer;">🔄 Reset All</button>
        </div>
        <div style="margin-top: 12px; font-size: 10px; color: #666;">
            Console: window.statusBarMock
        </div>
    `;

    document.body.appendChild(panel);
    console.log('[StatusBarMock] Debug panel created');
}

function removeDebugPanel() {
    const panel = document.getElementById('mockDebugPanel');
    if (panel) {
        panel.remove();
        console.log('[StatusBarMock] Debug panel removed');
    }
}

// ============================================
// Export to Window for Console Access
// ============================================
window.statusBarMock = {
    // Timer controls
    startTimer: startContestTimer,
    stopTimer: stopContestTimer,
    resetTimer: resetContestTimer,

    // Prompt controls
    usePrompt,
    resetPrompts,

    // Test & Accuracy
    runTest,
    setAccuracy,

    // Score
    addScore,
    setScore,

    // State setters
    setTimeElapsed,
    setPromptsUsed,
    setPromptSpeed,
    expireTime,

    // Initialize & Reset
    init: initMock,
    reset: resetAll,

    // Demo
    demo: startDemoMode,

    // Debug Panel
    showPanel: createDebugPanel,
    hidePanel: removeDebugPanel,

    // State access
    getState: () => ({ ...mockState }),
    getConfig: () => ({ ...STATUS_BAR_CONFIG })
};

// ============================================
// Auto-initialization
// ============================================
const autoInit = () => {
    // Only initialize mock if enabled (USE_FALLBACK is true)
    if (!MOCK_ENABLED) {
        return; // Don't run mock when using real backend
    }
    
    // Set initial mock values
    initMock({
        timeElapsed: 358,           // ~6 minutes elapsed
        promptsUsed: 3,             // 3 prompts used
        promptSpeed: 45,            // 45 seconds into current prompt
        accuracy: 10,               // 10% accuracy
        score: 308898,              // Initial score
        autoStart: false
    });

    // Show debug panel only if enabled
    if (DEBUG_PANEL_ENABLED) {
        createDebugPanel();
    }

    console.log('[StatusBarMock] Auto-initialized. Use window.statusBarMock to control.');
};

// Run after DOM is ready
if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', () => setTimeout(autoInit, 500));
} else {
    setTimeout(autoInit, 500);
}

// Export for ES modules
export {
    initMock,
    resetAll,
    startContestTimer,
    stopContestTimer,
    usePrompt,
    runTest,
    setAccuracy,
    addScore,
    setScore,
    startDemoMode,
    createDebugPanel,
    removeDebugPanel
};
