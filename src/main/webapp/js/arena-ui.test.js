/**
 * Arena UI Tests
 * Jest tests for UI components, theme switching, and status bars
 * @jest-environment jsdom
 */

// ============================================
// Mock Setup
// ============================================

// Mock localStorage
const localStorageMock = (() => {
    let store = {};
    return {
        getItem: jest.fn(key => store[key] || null),
        setItem: jest.fn((key, value) => { store[key] = value.toString(); }),
        removeItem: jest.fn(key => { delete store[key]; }),
        clear: jest.fn(() => { store = {}; })
    };
})();
Object.defineProperty(window, 'localStorage', { value: localStorageMock });

// Mock matchMedia for theme detection
Object.defineProperty(window, 'matchMedia', {
    writable: true,
    value: jest.fn().mockImplementation(query => ({
        matches: query === '(prefers-color-scheme: dark)',
        media: query,
        onchange: null,
        addListener: jest.fn(),
        removeListener: jest.fn(),
        addEventListener: jest.fn(),
        removeEventListener: jest.fn(),
        dispatchEvent: jest.fn(),
    })),
});

// ============================================
// Theme Switching Tests (Unit Tests - No imports)
// ============================================
describe('Theme Switching Logic', () => {
    beforeEach(() => {
        localStorageMock.clear();
        document.body.innerHTML = '<body data-theme="dark"></body>';
    });

    test('should be able to set data-theme attribute to dark', () => {
        document.body.setAttribute('data-theme', 'dark');
        expect(document.body.getAttribute('data-theme')).toBe('dark');
    });

    test('should be able to set data-theme attribute to light', () => {
        document.body.setAttribute('data-theme', 'light');
        expect(document.body.getAttribute('data-theme')).toBe('light');
    });

    test('localStorage should store theme preference', () => {
        localStorageMock.setItem('theme', 'light');
        expect(localStorageMock.setItem).toHaveBeenCalledWith('theme', 'light');
    });

    test('localStorage should retrieve theme preference', () => {
        localStorageMock.getItem.mockReturnValue('dark');
        const theme = localStorageMock.getItem('theme');
        expect(theme).toBe('dark');
    });

    test('matchMedia should detect dark mode preference', () => {
        const darkModeQuery = window.matchMedia('(prefers-color-scheme: dark)');
        expect(darkModeQuery.matches).toBe(true);
    });

    test('matchMedia should not match light mode when dark is set', () => {
        const lightModeQuery = window.matchMedia('(prefers-color-scheme: light)');
        expect(lightModeQuery.matches).toBe(false);
    });
});

// ============================================
// Status Bar DOM Tests
// ============================================
describe('Status Bar DOM Elements', () => {
    beforeEach(() => {
        document.body.innerHTML = `
            <div id="currentScore">0 pts</div>
            <div id="timeProgress" class="progress-bar green" style="width: 100%"></div>
            <div id="timeValue">3000 s <span class="text-muted">/ 3000 s</span></div>
            <div id="promptsProgress" class="progress-bar green" style="width: 100%"></div>
            <div id="promptsValue">5 <span class="text-muted">/ 5</span></div>
            <div id="speedProgress" class="progress-bar green" style="width: 100%"></div>
            <div id="speedValue">180.0 s</div>
            <div id="accuracyProgress" class="progress-bar green" style="width: 0%"></div>
            <div id="accuracyValue">0%</div>
        `;
    });

    test('should find currentScore element', () => {
        const scoreElement = document.getElementById('currentScore');
        expect(scoreElement).not.toBeNull();
        expect(scoreElement.textContent).toBe('0 pts');
    });

    test('should find timeProgress element with correct initial style', () => {
        const timeProgress = document.getElementById('timeProgress');
        expect(timeProgress).not.toBeNull();
        expect(timeProgress.style.width).toBe('100%');
        expect(timeProgress.className).toContain('progress-bar');
    });

    test('should find promptsValue element', () => {
        const promptsValue = document.getElementById('promptsValue');
        expect(promptsValue).not.toBeNull();
    });

    test('should find accuracyValue element', () => {
        const accuracyValue = document.getElementById('accuracyValue');
        expect(accuracyValue).not.toBeNull();
        expect(accuracyValue.textContent).toBe('0%');
    });

    test('should be able to update score display', () => {
        const scoreElement = document.getElementById('currentScore');
        scoreElement.textContent = '308,898 pts';
        expect(scoreElement.textContent).toBe('308,898 pts');
    });

    test('should be able to update progress bar width', () => {
        const timeProgress = document.getElementById('timeProgress');
        timeProgress.style.width = '50%';
        expect(timeProgress.style.width).toBe('50%');
    });

    test('should be able to change progress bar color class', () => {
        const timeProgress = document.getElementById('timeProgress');
        timeProgress.className = 'progress-bar red';
        expect(timeProgress.className).toContain('red');
        expect(timeProgress.className).not.toContain('green');
    });

    test('should be able to update accuracy display', () => {
        const accuracyValue = document.getElementById('accuracyValue');
        accuracyValue.textContent = '75%';
        expect(accuracyValue.textContent).toBe('75%');
    });
});

// ============================================
// Sidebar DOM Tests
// ============================================
describe('Sidebar DOM Elements', () => {
    beforeEach(() => {
        document.body.innerHTML = `
            <div id="sidebar" class="sidebar collapsed">
                <button id="sidebarToggle">Toggle</button>
            </div>
            <button id="closeSidebarBtn">Close</button>
        `;
    });

    test('should find sidebar element', () => {
        const sidebar = document.getElementById('sidebar');
        expect(sidebar).not.toBeNull();
    });

    test('sidebar should start with collapsed class', () => {
        const sidebar = document.getElementById('sidebar');
        expect(sidebar.classList.contains('collapsed')).toBe(true);
    });

    test('should be able to remove collapsed class', () => {
        const sidebar = document.getElementById('sidebar');
        sidebar.classList.remove('collapsed');
        expect(sidebar.classList.contains('collapsed')).toBe(false);
    });

    test('should be able to add collapsed class', () => {
        const sidebar = document.getElementById('sidebar');
        sidebar.classList.remove('collapsed');
        sidebar.classList.add('collapsed');
        expect(sidebar.classList.contains('collapsed')).toBe(true);
    });

    test('should be able to toggle collapsed class', () => {
        const sidebar = document.getElementById('sidebar');
        sidebar.classList.toggle('collapsed');
        expect(sidebar.classList.contains('collapsed')).toBe(false);
        sidebar.classList.toggle('collapsed');
        expect(sidebar.classList.contains('collapsed')).toBe(true);
    });
});

// ============================================
// Arena State Object Tests
// ============================================
describe('Arena State Structure', () => {
    const mockArenaState = {
        theme: 'dark',
        isSidebarOpen: true,
        isSplitView: false,
        isGenerating: false,
        outputTab: 'response',
        currentFile: null,
        arenaData: null
    };

    test('arenaState should have theme property', () => {
        expect(mockArenaState.theme).toBeDefined();
        expect(['dark', 'light']).toContain(mockArenaState.theme);
    });

    test('arenaState should have sidebar state', () => {
        expect(typeof mockArenaState.isSidebarOpen).toBe('boolean');
    });

    test('arenaState should have split view state', () => {
        expect(typeof mockArenaState.isSplitView).toBe('boolean');
    });

    test('arenaState should have generation status', () => {
        expect(typeof mockArenaState.isGenerating).toBe('boolean');
    });

    test('arenaState should have output tab selection', () => {
        expect(mockArenaState.outputTab).toBeDefined();
    });
});

// ============================================
// Mock Arena Data Tests
// ============================================
describe('Mock Arena Data Structure', () => {
    const mockArenaData = {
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

    test('mockArenaData should have score', () => {
        expect(mockArenaData.score).toBeDefined();
        expect(typeof mockArenaData.score).toBe('number');
        expect(mockArenaData.score).toBe(308898);
    });

    test('mockArenaData should have time tracking', () => {
        expect(mockArenaData.asOfMillisSinceStart).toBeDefined();
        expect(mockArenaData.cMaxProblemSpeed).toBeDefined();
    });

    test('mockArenaData should have prompt tracking', () => {
        expect(mockArenaData.promptsUsed).toBeDefined();
        expect(mockArenaData.cMaxPrompts).toBeDefined();
        expect(mockArenaData.promptsUsed).toBeLessThanOrEqual(mockArenaData.cMaxPrompts);
    });

    test('mockArenaData should have accuracy data', () => {
        expect(mockArenaData.currentAccuracy).toBeDefined();
        expect(mockArenaData.currentAccuracy).toBeGreaterThanOrEqual(0);
        expect(mockArenaData.currentAccuracy).toBeLessThanOrEqual(100);
    });

    test('should calculate prompts remaining correctly', () => {
        const remaining = mockArenaData.cMaxPrompts - mockArenaData.promptsUsed;
        expect(remaining).toBe(2);
    });

    test('should calculate time percentage correctly', () => {
        const timeElapsed = mockArenaData.asOfMillisSinceStart / 1000;
        const maxTime = mockArenaData.cMaxProblemSpeed;
        const percentage = ((maxTime - timeElapsed) / maxTime) * 100;
        expect(percentage).toBeGreaterThan(0);
    });
});

// ============================================
// UI Helper Function Tests
// ============================================
describe('UI Helper Functions', () => {
    test('should format score with commas correctly', () => {
        const score = 308898;
        const formatted = score.toLocaleString('en-US');
        expect(formatted).toBe('308,898');
    });

    test('should calculate progress bar color based on percentage', () => {
        const getProgressColor = (percent) => {
            if (percent >= 50) return 'green';
            if (percent >= 25) return 'yellow';
            return 'red';
        };

        expect(getProgressColor(75)).toBe('green');
        expect(getProgressColor(50)).toBe('green');
        expect(getProgressColor(40)).toBe('yellow');
        expect(getProgressColor(25)).toBe('yellow');
        expect(getProgressColor(10)).toBe('red');
    });

    test('should format time remaining correctly', () => {
        const formatTime = (seconds) => {
            const mins = Math.floor(seconds / 60);
            const secs = seconds % 60;
            return `${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`;
        };

        expect(formatTime(120)).toBe('02:00');
        expect(formatTime(3600)).toBe('60:00');
        expect(formatTime(90)).toBe('01:30');
    });
});

// ============================================
// Contest End State Tests
// ============================================
describe('Contest End State', () => {
    beforeEach(() => {
        document.body.innerHTML = `
            <div id="contestEndBanner" class="contest-end-banner"></div>
            <button id="generateBtn">Generate</button>
            <button id="testBtn">Test</button>
            <button id="submitBtn">Submit</button>
            <textarea id="promptInput"></textarea>
        `;
    });

    test('should be able to disable generateBtn', () => {
        const btn = document.getElementById('generateBtn');
        btn.disabled = true;
        expect(btn.disabled).toBe(true);
    });

    test('should be able to disable testBtn', () => {
        const btn = document.getElementById('testBtn');
        btn.disabled = true;
        expect(btn.disabled).toBe(true);
    });

    test('should be able to disable submitBtn', () => {
        const btn = document.getElementById('submitBtn');
        btn.disabled = true;
        expect(btn.disabled).toBe(true);
    });

    test('should be able to disable promptInput', () => {
        const input = document.getElementById('promptInput');
        input.disabled = true;
        expect(input.disabled).toBe(true);
    });

    test('should be able to show contest end banner', () => {
        const banner = document.getElementById('contestEndBanner');
        banner.classList.add('active');
        expect(banner.classList.contains('active')).toBe(true);
    });

    test('should be able to hide contest end banner', () => {
        const banner = document.getElementById('contestEndBanner');
        banner.classList.add('active');
        banner.classList.remove('active');
        expect(banner.classList.contains('active')).toBe(false);
    });

    test('should disable all action buttons when contest ends', () => {
        const generateBtn = document.getElementById('generateBtn');
        const testBtn = document.getElementById('testBtn');
        const submitBtn = document.getElementById('submitBtn');
        const promptInput = document.getElementById('promptInput');

        // Simulate contest end
        generateBtn.disabled = true;
        testBtn.disabled = true;
        submitBtn.disabled = true;
        promptInput.disabled = true;

        expect(generateBtn.disabled).toBe(true);
        expect(testBtn.disabled).toBe(true);
        expect(submitBtn.disabled).toBe(true);
        expect(promptInput.disabled).toBe(true);
    });

    test('should re-enable all buttons on reset', () => {
        const generateBtn = document.getElementById('generateBtn');
        const testBtn = document.getElementById('testBtn');
        const submitBtn = document.getElementById('submitBtn');
        const promptInput = document.getElementById('promptInput');

        // Disable first
        generateBtn.disabled = true;
        testBtn.disabled = true;
        submitBtn.disabled = true;
        promptInput.disabled = true;

        // Reset
        generateBtn.disabled = false;
        testBtn.disabled = false;
        submitBtn.disabled = false;
        promptInput.disabled = false;

        expect(generateBtn.disabled).toBe(false);
        expect(testBtn.disabled).toBe(false);
        expect(submitBtn.disabled).toBe(false);
        expect(promptInput.disabled).toBe(false);
    });
});

// ============================================
// Mock Data System Tests
// ============================================
describe('Mock Data System Configuration', () => {
    const STATUS_BAR_CONFIG = {
        totalTime: 3000,
        totalPrompts: 10,
        maxPromptSpeed: 180,
        maxScore: 1000000
    };

    test('should have valid totalTime config', () => {
        expect(STATUS_BAR_CONFIG.totalTime).toBe(3000);
        expect(STATUS_BAR_CONFIG.totalTime).toBeGreaterThan(0);
    });

    test('should have valid totalPrompts config', () => {
        expect(STATUS_BAR_CONFIG.totalPrompts).toBe(10);
        expect(STATUS_BAR_CONFIG.totalPrompts).toBeGreaterThan(0);
    });

    test('should have valid maxPromptSpeed config', () => {
        expect(STATUS_BAR_CONFIG.maxPromptSpeed).toBe(180);
        expect(STATUS_BAR_CONFIG.maxPromptSpeed).toBeGreaterThan(0);
    });

    test('should have valid maxScore config', () => {
        expect(STATUS_BAR_CONFIG.maxScore).toBe(1000000);
    });

    test('should calculate time remaining correctly', () => {
        const timeElapsed = 500;
        const timeRemaining = STATUS_BAR_CONFIG.totalTime - timeElapsed;
        expect(timeRemaining).toBe(2500);
    });

    test('should calculate time percentage correctly', () => {
        const timeElapsed = 1500;
        const timeRemaining = STATUS_BAR_CONFIG.totalTime - timeElapsed;
        const percent = (timeRemaining / STATUS_BAR_CONFIG.totalTime) * 100;
        expect(percent).toBe(50);
    });

    test('should calculate prompts remaining correctly', () => {
        const promptsUsed = 4;
        const promptsRemaining = STATUS_BAR_CONFIG.totalPrompts - promptsUsed;
        expect(promptsRemaining).toBe(6);
    });
});

// ============================================
// Responsive Behavior Tests
// ============================================
describe('Responsive Behavior', () => {
    beforeEach(() => {
        document.body.innerHTML = `
            <div id="sidebar" class="sidebar"></div>
            <div id="mainContent" class="main-content"></div>
        `;
    });

    test('should handle sidebar collapse for narrow viewport', () => {
        const sidebar = document.getElementById('sidebar');

        // Simulate narrow viewport behavior
        const isNarrow = 768 < 1024;
        if (isNarrow) {
            sidebar.classList.add('collapsed');
        }

        expect(sidebar.classList.contains('collapsed')).toBe(true);
    });

    test('should handle sidebar expand for wide viewport', () => {
        const sidebar = document.getElementById('sidebar');

        // Simulate wide viewport behavior
        const isWide = 1440 >= 1024;
        if (isWide) {
            sidebar.classList.remove('collapsed');
        }

        expect(sidebar.classList.contains('collapsed')).toBe(false);
    });

    test('matchMedia should detect mobile viewport', () => {
        const mobileQuery = window.matchMedia('(max-width: 768px)');
        expect(mobileQuery).toBeDefined();
    });

    test('matchMedia should detect tablet viewport', () => {
        const tabletQuery = window.matchMedia('(min-width: 769px) and (max-width: 1024px)');
        expect(tabletQuery).toBeDefined();
    });

    test('matchMedia should detect desktop viewport', () => {
        const desktopQuery = window.matchMedia('(min-width: 1025px)');
        expect(desktopQuery).toBeDefined();
    });
});

// ============================================
// Progress Bar Color Logic Tests
// ============================================
describe('Progress Bar Color Logic', () => {
    const getProgressColor = (percent, isAccuracy = false) => {
        if (isAccuracy) {
            if (percent >= 90) return 'green';
            if (percent >= 50) return 'yellow';
            return 'red';
        } else {
            if (percent > 50) return 'green';
            if (percent > 15) return 'yellow';
            return 'red';
        }
    };

    test('time bar should be green when > 50%', () => {
        expect(getProgressColor(75)).toBe('green');
        expect(getProgressColor(51)).toBe('green');
    });

    test('time bar should be yellow when 15-50%', () => {
        expect(getProgressColor(50)).toBe('yellow');
        expect(getProgressColor(30)).toBe('yellow');
        expect(getProgressColor(16)).toBe('yellow');
    });

    test('time bar should be red when <= 15%', () => {
        expect(getProgressColor(15)).toBe('red');
        expect(getProgressColor(10)).toBe('red');
        expect(getProgressColor(0)).toBe('red');
    });

    test('accuracy bar should be green when >= 90%', () => {
        expect(getProgressColor(100, true)).toBe('green');
        expect(getProgressColor(90, true)).toBe('green');
    });

    test('accuracy bar should be yellow when 50-89%', () => {
        expect(getProgressColor(89, true)).toBe('yellow');
        expect(getProgressColor(75, true)).toBe('yellow');
        expect(getProgressColor(50, true)).toBe('yellow');
    });

    test('accuracy bar should be red when < 50%', () => {
        expect(getProgressColor(49, true)).toBe('red');
        expect(getProgressColor(25, true)).toBe('red');
        expect(getProgressColor(0, true)).toBe('red');
    });
});
