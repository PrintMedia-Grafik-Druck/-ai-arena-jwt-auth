/**
 * Arena UI Module
 * Handles all UI interactions for the redesigned arena interface
 * Integrates with both real API (client.js) and mock data (arena-mock.js)
 */

import { callApi } from './client.js';
import { USE_FALLBACK } from './globals.js';
import { loadAllContestantStates, state } from './state.js';
import {
    mockArenaState,
    mockProblemMetadata,
    mockFileSystem,
    getMockFileContent,
    generateMockBuildOutput,
    generateMockGeminiResponse,
    simulateDelay
} from './arena-mock.js';


/**
 * Calculates the current bonus timer value for the prompt.
 * Tracks real-time elapsed since last server fetch.
 * @returns {number} Remaining time in seconds
 */
function getPromptBonusTimerValue() {
    if (!arenaState.serverArenaStateFetchedAt || !arenaState.arenaData) {
        return arenaState.arenaData?.cMaxPromptSpeed || 180;
    }
    const elapsedSinceServerFetch = Date.now() - arenaState.serverArenaStateFetchedAt;
    const maxPromptSpeed = arenaState.arenaData.cMaxPromptSpeed || 180;
    const serverPromptTime = arenaState.serverAsOfMillisSincePrompt || 0;
    const remainingTime = maxPromptSpeed - (serverPromptTime + elapsedSinceServerFetch) / 1000;
    return Math.max(0, remainingTime);
}

/**
 * Calculates the current bonus timer value for the entire problem.
 * Tracks real-time elapsed since last server fetch.
 * @returns {number} Remaining time in seconds
 */
function getProblemBonusTimerValue() {
    if (!arenaState.serverArenaStateFetchedAt || !arenaState.arenaData) {
        return arenaState.arenaData?.cMaxProblemSpeed || 3000;
    }
    const elapsedSinceServerFetch = Date.now() - arenaState.serverArenaStateFetchedAt;
    const maxProblemSpeed = arenaState.arenaData.cMaxProblemSpeed || 3000;
    const serverStartTime = arenaState.serverAsOfMillisSinceStart || 0;
    
    // Calculate total elapsed time in seconds, ensuring it's not negative
    const totalElapsedSeconds = Math.max(0, (serverStartTime + elapsedSinceServerFetch) / 1000);
    
    // Calculate remaining time, clamped between 0 and maxProblemSpeed
    const remainingTime = maxProblemSpeed - totalElapsedSeconds;
    return Math.min(maxProblemSpeed, Math.max(0, remainingTime));
}

// ============================================
// Application State
// ============================================
export const arenaState = {
    theme: 'dark',
    activeLeftTab: 'problem',
    activeMainTab: 'gemini-main',
    activeOutputTab: 'response',
    isSplitView: false,
    isSidebarOpen: true,
    isContestActive: false,
    isViewOnly: false,  // View-only mode (no Generate/Test/Submit)
    contestId: '',
    userId: '',
    generatedFiles: {},
    contestEndTime: null,
    timerInterval: null,

    // Server sync tracking (for accurate real-time countdown)
    serverArenaStateFetchedAt: null,
    serverAsOfMillisSinceStart: null,
    serverAsOfMillisSincePrompt: null,

    // Data from API or mock
    arenaData: null,
    problemMetadata: null,
    problemState: null,
    permanentState: null,
    fileSystem: [],
    srcFileContents: null, // Raw file contents from srcContents API (path -> content map)

    // UI State
    geminiResponse: '',
    buildLog: '',
    projectStructure: null,

    // Dashboard Data
    dashboardData: [
        {
            id: 'c1',
            title: 'Keep Lambdas Warm',
            difficulty: 'Easy',
            registrants: 43,
            submissions: 21,
            completed: false,
            userRegistered: false,
            userSubmitted: false,
            startTime: Date.now() - 86400000  // Started yesterday (active)
        },
        {
            id: 'c2',
            title: 'Median of Two Sorted Arrays',
            difficulty: 'Easy',
            registrants: 69,
            submissions: 56,
            completed: true,
            userRegistered: true,
            userSubmitted: true,
            startTime: Date.now() - 172800000  // Started 2 days ago
        },
        {
            id: 'c3',
            title: 'Longest Substring Without Repeating Characters',
            difficulty: 'Easy',
            registrants: 101,
            submissions: 48,
            completed: true,
            userRegistered: true,
            userSubmitted: true,
            startTime: Date.now() - 259200000  // Started 3 days ago
        },
        {
            id: 'c4',
            title: 'Nth Fibonacci Discovery',
            difficulty: 'Medium',
            registrants: 36,
            submissions: 16,
            completed: false,
            userRegistered: true,
            userSubmitted: false,
            startTime: Date.now() - 43200000  // Started 12 hours ago (registered but not submitted)
        },
        {
            id: 'c5',
            title: 'Binary Tree Level Order Traversal',
            difficulty: 'Medium',
            registrants: 44,
            submissions: 5,
            completed: false,
            userRegistered: false,
            userSubmitted: false,
            startTime: Date.now() - 21600000  // Started 6 hours ago
        },
        {
            id: 'c6',
            title: 'Trapping Rain Water',
            difficulty: 'Medium',
            registrants: 62,
            submissions: 40,
            completed: true,
            userRegistered: true,
            userSubmitted: true,
            startTime: Date.now() - 345600000  // Started 4 days ago
        },
        {
            id: 'c7',
            title: 'Find the Longest Word',
            difficulty: 'Hard',
            registrants: 11,
            submissions: 6,
            completed: false,
            userRegistered: true,
            userSubmitted: false,
            startTime: Date.now() + 86400000  // Starts tomorrow (future, registered)
        },
        {
            id: 'c8',
            title: 'Longest Substring With Repeating Characters',
            difficulty: 'Hard',
            registrants: 21,
            submissions: 4,
            completed: false,
            userRegistered: false,
            userSubmitted: false,
            startTime: Date.now() + 172800000  // Starts in 2 days (future)
        },
        {
            id: 'c9',
            title: 'New Problem with Long Name Title Comes Here',
            difficulty: 'Hard',
            registrants: 10,
            submissions: 3,
            completed: false,
            userRegistered: false,
            userSubmitted: false,
            startTime: Date.now() - 3600000  // Started 1 hour ago
        }
    ]
};

// ============================================
// DOM Elements Cache
// ============================================
let elements = {};

// ============================================
// Initialize DOM Elements
// ============================================
export function initElements() {
    elements = {
        // Pages
        registerPage: document.getElementById('registerPage'),
        arenaPage: document.getElementById('arenaPage'),
        dashboardPage: document.getElementById('dashboardPage'), // New


        // Registration
        contestIdInput: document.getElementById('contestId'),
        userIdInput: document.getElementById('userId'),
        registerBtn: document.getElementById('registerBtn'),
        joinBtn: document.getElementById('joinBtn'),

        // Header
        problemName: document.getElementById('problemName'),
        themeToggle: document.getElementById('themeToggle'),
        registerNavBtn: document.getElementById('registerNavBtn'),
        dashboardBtn: document.getElementById('dashboardBtn'), // Enable this
        headerUsername: document.getElementById('headerUsername'), // Username display

        // Dashboard
        contestList: document.getElementById('contestList'),
        dashboardThemeToggle: document.getElementById('dashboardThemeToggle'),


        // Status Bars
        currentScore: document.getElementById('currentScore'),
        timeProgress: document.getElementById('timeProgress'),
        timeValue: document.getElementById('timeValue'),
        promptsProgress: document.getElementById('promptsProgress'),
        promptsValue: document.getElementById('promptsValue'),
        speedProgress: document.getElementById('speedProgress'),
        speedValue: document.getElementById('speedValue'),
        accuracyProgress: document.getElementById('accuracyProgress'),
        accuracyValue: document.getElementById('accuracyValue'),

        // Sidebar
        sidebar: document.getElementById('sidebar'),
        problemTab: document.getElementById('problemTab'),
        structureTab: document.getElementById('structureTab'),
        sidebarContent: document.getElementById('sidebarContent'),
        closeSidebar: document.getElementById('closeSidebar'),
        openSidebarBtn: document.getElementById('openSidebarBtn'),
        leftResizeHandle: document.getElementById('leftResizeHandle'),

        // Main Panel
        mainPanel: document.getElementById('mainPanel'),
        mainTabs: document.getElementById('mainTabs'),
        geminiTabBtn: document.getElementById('geminiTabBtn'),
        geminiInterface: document.getElementById('geminiInterface'),
        splitLeftCodeContainer: document.getElementById('splitLeftCodeContainer'),
        rightSplitPanel: document.getElementById('rightSplitPanel'),
        rightGeminiTabBtn: document.getElementById('rightGeminiTabBtn'),
        verticalResizeHandle: document.getElementById('verticalResizeHandle'),
        dropOverlay: document.getElementById('dropOverlay'),

        // Panes
        topPane: document.getElementById('topPane'),
        bottomPane: document.getElementById('bottomPane'),
        horizontalResizeHandle: document.getElementById('horizontalResizeHandle'),

        // Content Containers
        promptContainer: document.getElementById('promptContainer'),
        unifiedCodeContainer: document.getElementById('unifiedCodeContainer'),
        unifiedCodeDisplay: document.getElementById('unifiedCodeDisplay'),
        splitCodeDisplay: document.getElementById('splitCodeDisplay'),
        promptInput: document.getElementById('promptInput'),
        charCounter: document.getElementById('charCounter'),

        // Action Buttons
        generateBtn: document.getElementById('generateBtn'),
        generateIcon: document.getElementById('generateIcon'),
        testBtn: document.getElementById('testBtn'),
        submitBtn: document.getElementById('submitBtn'),

        // Output
        outputTabs: document.getElementById('outputTabs'),
        outputDisplay: document.getElementById('outputDisplay'),

        // Modal
        alertModal: document.getElementById('alertModal'),
        alertMessage: document.getElementById('alertMessage'),
        alertOk: document.getElementById('alertOk'),

        // Contest End
        contestEndBanner: document.getElementById('contestEndBanner')
    };

    return elements;
}

// ============================================
// Safe Event Listener Helper
// ============================================
function safeAddEventListener(element, event, handler) {
    if (element) {
        element.addEventListener(event, handler);
    }
}

// ============================================
// Alert/Modal Functions
// ============================================
export function showAlert(message) {
    if (elements.alertMessage) {
        elements.alertMessage.textContent = message;
    }
    if (elements.alertModal) {
        elements.alertModal.classList.add('active');
        elements.alertModal.style.display = 'flex';
    }
}

export function hideAlert() {
    if (elements.alertModal) {
        elements.alertModal.classList.remove('active');
        elements.alertModal.style.display = 'none';
    }
}

// ============================================
// Page Navigation
// ============================================
export function showArena() {
    if (elements.registerPage) elements.registerPage.classList.remove('active');
    if (elements.dashboardPage) elements.dashboardPage.classList.add('hidden'); // Hide dashboard
    if (elements.arenaPage) elements.arenaPage.classList.remove('hidden');
}

/**
 * Update the username display in the header
 * @param {string} username - The username to display
 */
function updateHeaderUsername(username) {
    if (elements.headerUsername) {
        elements.headerUsername.textContent = username || '';
    }
}

export function showRegister() {
    if (elements.arenaPage) elements.arenaPage.classList.add('hidden');
    if (elements.dashboardPage) elements.dashboardPage.classList.add('hidden'); // Hide dashboard
    if (elements.registerPage) elements.registerPage.classList.add('active');

    // Fetch current contest to auto-populate registration form
    if (!USE_FALLBACK) {
        fetchCurrentContest(
            elements.problemName || document.createElement('span'),  // Contest name display (fallback to dummy element)
            document.createElement('span'),  // Start time display (not used in arena-ui)
            elements.contestIdInput || document.createElement('input')  // Contest ID input
        );
    }
}

export function showDashboard() {
    if (elements.arenaPage) elements.arenaPage.classList.add('hidden');
    if (elements.registerPage) elements.registerPage.classList.remove('active');
    if (elements.dashboardPage) elements.dashboardPage.classList.remove('hidden');

    // Try to fetch real contests from API
    fetchAllContests().then(success => {
        if (!success) {
            console.log('Using fallback mock data for dashboard');
        }
        // Load additional stats (registrants, submissions) and render
        if (!USE_FALLBACK) {
            loadDashboardContestStats();
        } else {
            renderDashboardList();
        }
    });
}

/**
 * Fetch all contests from backend API
 * @returns {Promise<boolean>} true if successful, false otherwise
 */
async function fetchAllContests() {
    try {
        const contests = await callApi('GET', 'admin/contests', null, true);
        if (contests && Array.isArray(contests)) {
            arenaState.dashboardData = contests.map(contest => ({
                id: contest.contestId || contest.id,
                title: contest.problemMetadata?.problemName || 'Unnamed Contest',
                difficulty: contest.problemMetadata?.difficulty || 'Medium',
                registrants: contest.registeredUsers?.length || 0,
                submissions: 0, // Will be fetched separately
                completed: contest.endTimeMillis < Date.now(),
                userRegistered: false, // Needs user context
                userSubmitted: false,
                startTime: contest.startTimeMillis
            }));
            console.log(`Loaded ${arenaState.dashboardData.length} contests from API`);
            return true;
        }
    } catch (e) {
        console.log('Failed to fetch contests from API:', e.message);
    }
    return false;
}

// ============================================
// Theme Management
// ============================================
export function loadTheme() {
    // Check for saved theme first
    let savedTheme = localStorage.getItem('theme');

    // If no saved theme, detect system preference
    if (!savedTheme) {
        if (window.matchMedia && window.matchMedia('(prefers-color-scheme: light)').matches) {
            savedTheme = 'light';
        } else {
            savedTheme = 'dark'; // Default to dark if preference not detected
        }
    }

    arenaState.theme = savedTheme;
    document.body.setAttribute('data-theme', savedTheme);
    updateThemeIcon();
}

function updateThemeIcon() {
    // Dark mode icon path (moon)
    const darkIconPath = 'M16.2226 24C15.0829 24 14.0143 23.7826 13.017 23.3478C12.0197 22.9129 11.1513 22.3252 10.4118 21.5846C9.67234 20.8441 9.0855 19.9744 8.6513 18.9756C8.2171 17.9769 8 16.9068 8 15.7654C8 14.026 8.48847 12.4498 9.46542 11.0366C10.4424 9.62335 11.7518 8.63139 13.3936 8.06067C13.6921 7.95197 13.9702 7.98933 14.228 8.17278C14.4858 8.35622 14.608 8.60421 14.5944 8.91675C14.5537 10.0718 14.7369 11.1724 15.1439 12.2188C15.551 13.2651 16.1616 14.1959 16.9757 15.0112C17.7898 15.8265 18.7193 16.438 19.7641 16.8456C20.8089 17.2533 21.9079 17.4367 23.0613 17.396C23.4141 17.3824 23.6753 17.5013 23.8449 17.7527C24.0145 18.0041 24.045 18.286 23.9365 18.5986C23.3394 20.2292 22.3387 21.5371 20.9344 22.5222C19.53 23.5074 17.9594 24 16.2226 24ZM16.2226 22.3694C17.4167 22.3694 18.5225 22.0704 19.5402 21.4725C20.5578 20.8746 21.3584 20.0525 21.9419 19.0062C20.7749 18.8975 19.6691 18.602 18.6243 18.1196C17.5795 17.6372 16.6433 16.9815 15.8156 16.1526C14.9879 15.3237 14.3298 14.3861 13.8413 13.3398C13.3529 12.2935 13.0611 11.186 12.9662 10.0174C11.9214 10.6017 11.1038 11.4068 10.5136 12.4328C9.92337 13.4587 9.62825 14.5696 9.62825 15.7654C9.62825 17.5998 10.2694 19.1591 11.5516 20.4432C12.8339 21.7273 14.3909 22.3694 16.2226 22.3694Z';

    // Light mode icon path (sun)
    const lightIconPath = 'M16 10.9091C15.7939 10.9091 15.6212 10.8394 15.4818 10.7C15.3424 10.5606 15.2727 10.3879 15.2727 10.1818V8.72727C15.2727 8.52121 15.3424 8.34848 15.4818 8.20909C15.6212 8.0697 15.7939 8 16 8C16.2061 8 16.3788 8.0697 16.5182 8.20909C16.6576 8.34848 16.7273 8.52121 16.7273 8.72727V10.1818C16.7273 10.3879 16.6576 10.5606 16.5182 10.7C16.3788 10.8394 16.2061 10.9091 16 10.9091ZM19.6 12.4C19.4667 12.2667 19.4 12.1 19.4 11.9C19.4 11.7 19.4667 11.5273 19.6 11.3818L20.6182 10.3455C20.7636 10.2 20.9364 10.1273 21.1364 10.1273C21.3364 10.1273 21.5091 10.2 21.6545 10.3455C21.7879 10.4788 21.8545 10.6485 21.8545 10.8545C21.8545 11.0606 21.7879 11.2303 21.6545 11.3636L20.6182 12.4C20.4848 12.5333 20.3152 12.6 20.1091 12.6C19.903 12.6 19.7333 12.5333 19.6 12.4ZM21.8182 16.7273C21.6121 16.7273 21.4394 16.6576 21.3 16.5182C21.1606 16.3788 21.0909 16.2061 21.0909 16C21.0909 15.7939 21.1606 15.6212 21.3 15.4818C21.4394 15.3424 21.6121 15.2727 21.8182 15.2727H23.2727C23.4788 15.2727 23.6515 15.3424 23.7909 15.4818C23.9303 15.6212 24 15.7939 24 16C24 16.2061 23.9303 16.3788 23.7909 16.5182C23.6515 16.6576 23.4788 16.7273 23.2727 16.7273H21.8182ZM16 24C15.7939 24 15.6212 23.9303 15.4818 23.7909C15.3424 23.6515 15.2727 23.4788 15.2727 23.2727V21.8182C15.2727 21.6121 15.3424 21.4394 15.4818 21.3C15.6212 21.1606 15.7939 21.0909 16 21.0909C16.2061 21.0909 16.3788 21.1606 16.5182 21.3C16.6576 21.4394 16.7273 21.6121 16.7273 21.8182V23.2727C16.7273 23.4788 16.6576 23.6515 16.5182 23.7909C16.3788 23.9303 16.2061 24 16 24ZM11.3818 12.4L10.3455 11.3818C10.2 11.2364 10.1273 11.0606 10.1273 10.8545C10.1273 10.6485 10.2 10.4788 10.3455 10.3455C10.4788 10.2121 10.6485 10.1455 10.8545 10.1455C11.0606 10.1455 11.2303 10.2121 11.3636 10.3455L12.4 11.3818C12.5333 11.5152 12.6 11.6848 12.6 11.8909C12.6 12.097 12.5333 12.2667 12.4 12.4C12.2545 12.5333 12.0848 12.6 11.8909 12.6C11.697 12.6 11.5273 12.5333 11.3818 12.4ZM20.6182 21.6545L19.6 20.6182C19.4667 20.4727 19.4 20.3 19.4 20.1C19.4 19.9 19.4667 19.7333 19.6 19.6C19.7333 19.4667 19.9 19.4 20.1 19.4C20.3 19.4 20.4727 19.4667 20.6182 19.6L21.6545 20.6182C21.8 20.7515 21.8697 20.9212 21.8636 21.1273C21.8576 21.3333 21.7879 21.5091 21.6545 21.6545C21.5091 21.8 21.3333 21.8727 21.1273 21.8727C20.9212 21.8727 20.7515 21.8 20.6182 21.6545ZM8.72727 16.7273C8.52121 16.7273 8.34848 16.6576 8.20909 16.5182C8.0697 16.3788 8 16.2061 8 16C8 15.7939 8.0697 15.6212 8.20909 15.4818C8.34848 15.3424 8.52121 15.2727 8.72727 15.2727H10.1818C10.3879 15.2727 10.5606 15.3424 10.7 15.4818C10.8394 15.6212 10.9091 15.7939 10.9091 16C10.9091 16.2061 10.8394 16.3788 10.7 16.5182C10.5606 16.6576 10.3879 16.7273 10.1818 16.7273H8.72727ZM10.3455 21.6545C10.2121 21.5212 10.1455 21.3515 10.1455 21.1455C10.1455 20.9394 10.2121 20.7697 10.3455 20.6364L11.3818 19.6C11.5152 19.4667 11.6818 19.4 11.8818 19.4C12.0818 19.4 12.2545 19.4667 12.4 19.6C12.5455 19.7455 12.6182 19.9182 12.6182 20.1182C12.6182 20.3182 12.5455 20.4909 12.4 20.6364L11.3818 21.6545C11.2364 21.8 11.0606 21.8727 10.8545 21.8727C10.6485 21.8727 10.4788 21.8 10.3455 21.6545ZM16 20.3636C14.7879 20.3636 13.7576 19.9394 12.9091 19.0909C12.0606 18.2424 11.6364 17.2121 11.6364 16C11.6364 14.7879 12.0606 13.7576 12.9091 12.9091C13.7576 12.0606 14.7879 11.6364 16 11.6364C17.2121 11.6364 18.2424 12.0606 19.0909 12.9091C19.9394 13.7576 20.3636 14.7879 20.3636 16C20.3636 17.2121 19.9394 18.2424 19.0909 19.0909C18.2424 19.9394 17.2121 20.3636 16 20.3636ZM16 18.9091C16.8 18.9091 17.4848 18.6242 18.0545 18.0545C18.6242 17.4848 18.9091 16.8 18.9091 16C18.9091 15.2 18.6242 14.5152 18.0545 13.9455C17.4848 13.3758 16.8 13.0909 16 13.0909C15.2 13.0909 14.5152 13.3758 13.9455 13.9455C13.3758 14.5152 13.0909 15.2 13.0909 16C13.0909 16.8 13.3758 17.4848 13.9455 18.0545C14.5152 18.6242 15.2 18.9091 16 18.9091Z';

    const icon = elements.themeToggle?.querySelector('svg path');
    if (icon) {
        icon.setAttribute('d', arenaState.theme === 'light' ? lightIconPath : darkIconPath);
    }

    // Also update dashboard toggle if exists
    const dashIcon = elements.dashboardThemeToggle?.querySelector('svg path');
    if (dashIcon) {
        dashIcon.setAttribute('d', arenaState.theme === 'light' ? lightIconPath : darkIconPath);
    }
}

export function toggleTheme() {
    arenaState.theme = arenaState.theme === 'dark' ? 'light' : 'dark';
    document.body.setAttribute('data-theme', arenaState.theme);
    localStorage.setItem('theme', arenaState.theme);
    updateThemeIcon();
}

// ============================================
// Sidebar Management
// ============================================
export function toggleSidebar() {
    arenaState.isSidebarOpen = !arenaState.isSidebarOpen;

    if (arenaState.isSidebarOpen) {
        elements.sidebar?.classList.remove('closed');
        elements.openSidebarBtn?.classList.add('hidden');
    } else {
        elements.sidebar?.classList.add('closed');
        elements.openSidebarBtn?.classList.remove('hidden');
    }

    localStorage.setItem('sidebarOpen', arenaState.isSidebarOpen);
}

export function switchLeftTab(tab) {
    arenaState.activeLeftTab = tab;
    elements.problemTab?.classList.toggle('active', tab === 'problem');
    elements.structureTab?.classList.toggle('active', tab === 'structure');
    localStorage.setItem('leftSidebarTab', tab);
    renderSidebarContent();
}

function renderDashboardList() {
    if (!elements.contestList) return;

    // Icons
    const userIcon = `<svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg"><path d="M20 21V19C20 17.9391 19.5786 16.9217 18.8284 16.1716C18.0783 15.4214 17.0609 15 16 15H8C6.93913 15 5.92172 15.4214 5.17157 16.1716C4.42143 16.9217 4 17.9391 4 19V21" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/><circle cx="12" cy="7" r="4" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/></svg>`;
    const fileIcon = `<svg width="16" height="16" viewBox="0 0 16 16" fill="none" xmlns="http://www.w3.org/2000/svg"><path d="M8.7832 1.33301C8.96098 1.33301 9.13088 1.36693 9.29199 1.43359C9.45295 1.50025 9.59467 1.59467 9.7168 1.7168L12.9502 4.9502C13.0723 5.07237 13.1668 5.21397 13.2334 5.375C13.3001 5.5361 13.333 5.70602 13.333 5.88379V13.333C13.333 13.6997 13.2025 14.0143 12.9414 14.2754C12.6804 14.5363 12.3665 14.667 12 14.667H4C3.63349 14.667 3.31964 14.5363 3.05859 14.2754C2.79748 14.0143 2.66699 13.6997 2.66699 13.333V2.66699C2.66699 2.30033 2.79748 1.98572 3.05859 1.72461C3.31964 1.46372 3.63349 1.33301 4 1.33301H8.7832ZM4 13.333H12V6H9.33301C9.14434 5.99993 8.98607 5.93619 8.8584 5.80859C8.73062 5.68082 8.66699 5.5219 8.66699 5.33301V2.66699H4V13.333ZM9.39258 7.3418C9.49103 7.34181 9.57198 7.37511 9.63574 7.44043L11.2373 9.08496C11.2721 9.12065 11.297 9.15955 11.3115 9.20117C11.326 9.24288 11.333 9.28827 11.333 9.33594C11.333 9.38344 11.326 9.42815 11.3115 9.46973C11.297 9.51137 11.2721 9.55023 11.2373 9.58594L9.63574 11.2305C9.56619 11.3018 9.48527 11.336 9.39258 11.333C9.29974 11.33 9.21806 11.2932 9.14844 11.2217C9.07888 11.1502 9.04397 11.065 9.04395 10.9668C9.04395 10.8686 9.07892 10.7834 9.14844 10.7119L10.498 9.32617L9.14844 7.94141C9.08465 7.87587 9.05273 7.7917 9.05273 7.69043C9.05282 7.58938 9.08478 7.50587 9.14844 7.44043C9.21226 7.37488 9.29394 7.3418 9.39258 7.3418ZM6.6123 7.33301C6.70784 7.33312 6.79084 7.36904 6.86035 7.44043C6.92987 7.5119 6.96386 7.59707 6.96387 7.69531C6.96387 7.79355 6.92987 7.87873 6.86035 7.9502L5.50195 9.34473L6.85156 10.7295C6.91537 10.795 6.94727 10.8792 6.94727 10.9805C6.94719 11.0815 6.91522 11.165 6.85156 11.2305C6.78774 11.296 6.70606 11.3291 6.60742 11.3291C6.50896 11.3291 6.42803 11.2958 6.36426 11.2305L4.7627 9.58594C4.72793 9.55023 4.70299 9.51137 4.68848 9.46973C4.67402 9.42815 4.66704 9.38344 4.66699 9.33594C4.66699 9.28827 4.67397 9.24288 4.68848 9.20117C4.70299 9.15955 4.72795 9.12065 4.7627 9.08496L6.36426 7.44043C6.43382 7.36913 6.51671 7.33301 6.6123 7.33301Z" fill="currentColor"/></svg>`;
    const checkIcon = `<svg width="24" height="24" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg"><path d="M9.55021 15.15L18.0252 6.675C18.2252 6.475 18.4585 6.375 18.7252 6.375C18.9919 6.375 19.2252 6.475 19.4252 6.675C19.6252 6.875 19.7252 7.1125 19.7252 7.3875C19.7252 7.6625 19.6252 7.9 19.4252 8.1L10.2502 17.3C10.0502 17.5 9.81687 17.6 9.55021 17.6C9.28354 17.6 9.05021 17.5 8.85021 17.3L4.55021 13C4.35021 12.8 4.25437 12.5625 4.26271 12.2875C4.27104 12.0125 4.37521 11.775 4.57521 11.575C4.77521 11.375 5.01271 11.275 5.28771 11.275C5.56271 11.275 5.80021 11.375 6.00021 11.575L9.55021 15.15Z" fill="#9BBC6D"/></svg>`;

    elements.contestList.innerHTML = arenaState.dashboardData.map(contest => {
        let badgeClass = 'badge-easy';
        if (contest.difficulty === 'Medium') badgeClass = 'badge-medium';
        if (contest.difficulty === 'Hard') badgeClass = 'badge-hard';

        let statusHtml = '';
        let actionHtml = '';

        // Determine row status: Completed, Registered, or Register button
        if (contest.completed) {
            // Status: Completed
            statusHtml = `
                <div class="status-completed">
                    ${checkIcon}
                    <span>Completed</span>
                </div>
            `;
        } else if (contest.userRegistered) {
            // Status: Registered (hide Register button)
            // Empty span placeholder for future icon - maintains alignment with Completed
            statusHtml = `
                <div class="status-registered">
                    <span class="status-icon"></span>
                    <span>Registered</span>
                </div>
            `;
        } else {
            // Status: Show Register button
            actionHtml = `<button class="btn-register-dashboard" data-id="${contest.id}">Register</button>`;
        }

        return `
            <div class="contest-row" data-contest-id="${contest.id}">
                <span class="contest-title">${contest.title}</span>
                <div class="contest-badge-col">
                    <span class="badge ${badgeClass}">${contest.difficulty} Level</span>
                </div>
                
                <div class="contest-status">
                    ${statusHtml}
                </div>
                
                <div class="stat-item stat-registrants">
                    ${userIcon}
                    <span>${contest.registrants} registrants</span>
                </div>
                
                <div class="stat-item stat-submissions">
                    ${fileIcon}
                    <span>${contest.submissions} submissions</span>
                </div>
                
                <div class="contest-action">
                    ${actionHtml}
                </div>
            </div>
        `;
    }).join('');

    // Add listeners to register buttons (stop propagation to prevent row click)
    elements.contestList.querySelectorAll('.btn-register-dashboard').forEach(btn => {
        btn.addEventListener('click', (e) => {
            e.stopPropagation(); // Prevent row click
            const contestId = e.currentTarget.dataset.id;
            // Go to standard register page with this ID prefilled
            showRegister();
            if (elements.contestIdInput) elements.contestIdInput.value = contestId;
        });
    });

    // Add click listeners to rows for entering arena
    elements.contestList.querySelectorAll('.contest-row').forEach(row => {
        row.addEventListener('click', (e) => {
            // Skip if clicked on register button
            if (e.target.closest('.btn-register-dashboard')) return;

            const contestId = row.dataset.contestId;
            const contest = arenaState.dashboardData.find(c => c.id === contestId);
            if (!contest) return;

            handleRowClick(contest);
        });
    });
}

/**
 * Handles row click from dashboard - determines if arena should be view-only
 * @param {object} contest - Contest data from dashboardData
 */
function handleRowClick(contest) {
    // Determine if view-only mode based on requirements:
    // 1. Has Register button (not registered) + click on row => view-only
    // 2. Completed => view-only
    // 3. Registered + not submitted => normal
    // 4. Registered + future contest (startTime > now) => view-only

    let isViewOnly = false;

    if (!contest.userRegistered) {
        // Not registered - view only
        isViewOnly = true;
    } else if (contest.completed) {
        // Completed - view only
        isViewOnly = true;
    } else if (contest.startTime > Date.now()) {
        // Future contest - view only
        isViewOnly = true;
    } else if (!contest.userSubmitted) {
        // Registered + started + not submitted - normal mode
        isViewOnly = false;
    }

    arenaState.isViewOnly = isViewOnly;
    arenaState.contestId = contest.id;

    console.log(`Opening arena for ${contest.id}, viewOnly: ${isViewOnly}`);

    // Enter arena with the contest
    enterArenaFromDashboard(contest);
}

/**
 * Fetch contest stats (registrants and submissions counts) from API
 * - Registrant count: GET /admin/contests/{contestId}/state -> registeredUsers.length
 * - Submissions count: GET /admin/contests/{contestId}/permanentStates -> sum of numSubmissions
 * @param {string} contestId - Contest ID
 * @returns {Promise<{registrants: number, submissions: number}>}
 */
async function fetchContestStats(contestId) {
    let registrants = 0;
    let submissions = 0;

    try {
        // Get registrant count from contest state
        const contestState = await callApi('GET', `admin/contests/${contestId}/state`, null, true);
        if (contestState && contestState.registeredUsers) {
            registrants = contestState.registeredUsers.length;
        }
    } catch (e) {
        console.log(`Failed to fetch contest state for ${contestId}:`, e.message);
    }

    try {
        // Get submissions count from permanent states
        const permanentStates = await callApi('GET', `admin/contests/${contestId}/permanentStates`, null, true);
        if (permanentStates && Array.isArray(permanentStates)) {
            // Sum up numSubmissions from all users
            submissions = permanentStates.reduce((sum, state) => sum + (state.numSubmissions || 0), 0);
        } else if (permanentStates && typeof permanentStates === 'object') {
            // If it's an object (map of userId -> state), sum the values
            submissions = Object.values(permanentStates).reduce((sum, state) => sum + (state.numSubmissions || 0), 0);
        }
    } catch (e) {
        console.log(`Failed to fetch permanent states for ${contestId}:`, e.message);
    }

    return { registrants, submissions };
}

/**
 * Load real contest stats into dashboardData from API
 * Call this on dashboard init to update mock data with real counts
 */
async function loadDashboardContestStats() {
    for (const contest of arenaState.dashboardData) {
        const stats = await fetchContestStats(contest.id);
        if (stats.registrants > 0 || stats.submissions > 0) {
            contest.registrants = stats.registrants;
            contest.submissions = stats.submissions;
            console.log(`Updated stats for ${contest.id}: ${stats.registrants} registrants, ${stats.submissions} submissions`);
        }
    }
    // Re-render dashboard with updated stats
    renderDashboardList();
}

// ============================================
// Sidebar Content Rendering
// ============================================
export function renderSidebarContent() {
    if (!elements.sidebarContent) return;

    if (arenaState.activeLeftTab === 'problem') {
        const problemText = arenaState.problemMetadata?.problemStatement ||
            mockProblemMetadata.problemStatement;
        
        // Parse markdown with marked.js if available
        // Handle escaped newlines (\n as literal string) by converting to actual newlines
        let htmlContent;
        if (typeof marked !== 'undefined') {
            // Convert escaped \n to actual newlines, then parse markdown
            const normalizedText = problemText.replace(/\\n/g, '\n');
            htmlContent = marked.parse(normalizedText);
        } else {
            // Fallback to pre tag if marked.js not loaded
            htmlContent = `<pre>${problemText}</pre>`;
        }
        elements.sidebarContent.innerHTML = `<div class="problem-markdown">${htmlContent}</div>`;
    } else {
        renderFileTree();
    }
}


function renderFileTree() {
    const fileSystem = arenaState.fileSystem.length > 0
        ? arenaState.fileSystem
        : mockFileSystem;

    const folderIcon = `<svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg"><path d="M4 20C3.45 20 2.97917 19.8042 2.5875 19.4125C2.19583 19.0208 2 18.55 2 18V6C2 5.45 2.19583 4.97917 2.5875 4.5875C2.97917 4.19583 3.45 4 4 4H9.175C9.44167 4 9.69583 4.05 9.9375 4.15C10.1792 4.25 10.3917 4.39167 10.575 4.575L12 6H20C20.55 6 21.0208 6.19583 21.4125 6.5875C21.8042 6.97917 22 7.45 22 8V18C22 18.55 21.8042 19.0208 21.4125 19.4125C21.0208 19.8042 20.55 20 20 20H4ZM4 18H20V8H11.175L9.175 6H4V18Z" fill="currentColor"/></svg>`;
    const fileIcon = `<svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg"><path d="M9 18H15C15.2833 18 15.5208 17.9042 15.7125 17.7125C15.9042 17.5208 16 17.2833 16 17C16 16.7167 15.9042 16.4792 15.7125 16.2875C15.5208 16.0958 15.2833 16 15 16H9C8.71667 16 8.47917 16.0958 8.2875 16.2875C8.09583 16.4792 8 16.7167 8 17C8 17.2833 8.09583 17.5208 8.2875 17.7125C8.47917 17.9042 8.71667 18 9 18ZM9 14H15C15.2833 14 15.5208 13.9042 15.7125 13.7125C15.9042 13.5208 16 13.2833 16 13C16 12.7167 15.9042 12.4792 15.7125 12.2875C15.5208 12.0958 15.2833 12 15 12H9C8.71667 12 8.47917 12.0958 8.2875 12.2875C8.09583 12.4792 8 12.7167 8 13C8 13.2833 8.09583 13.5208 8.2875 13.7125C8.47917 13.9042 8.71667 14 9 14ZM6 22C5.45 22 4.97917 21.8042 4.5875 21.4125C4.19583 21.0208 4 20.55 4 20V4C4 3.45 4.19583 2.97917 4.5875 2.5875C4.97917 2.19583 5.45 2 6 2H13.175C13.4417 2 13.6958 2.05 13.9375 2.15C14.1792 2.25 14.3917 2.39167 14.575 2.575L19.425 7.425C19.6083 7.60833 19.75 7.82083 19.85 8.0625C19.95 8.30417 20 8.55833 20 8.825V20C20 20.55 19.8042 21.0208 19.4125 21.4125C19.0208 21.8042 18.55 22 18 22H6ZM13 8V4H6V20H18V9H14C13.7167 9 13.4792 8.90417 13.2875 8.7125C13.0958 8.52083 13 8.28333 13 8Z" fill="currentColor"/></svg>`;

    function buildTreeHtml(nodes, parentPath = '') {
        if (!nodes || nodes.length === 0) return '';
        let html = '<ul>';
        nodes.forEach(node => {
            const fullPath = parentPath ? `${parentPath}/${node.name}` : node.name;
            if (node.type === 'folder') {
                html += `<li class="folder-container">
                    <div class="tree-row folder">
                        <span class="tree-icon">${folderIcon}</span>
                        <span>${node.name}</span>
                    </div>
                    ${buildTreeHtml(node.children, fullPath)}
                </li>`;
            } else {
                html += `<li>
                    <div class="tree-row file" data-file="${node.name}" data-fullpath="${fullPath}">
                        <span class="tree-icon">${fileIcon}</span>
                        <span>${node.name}</span>
                    </div>
                </li>`;
            }
        });
        html += '</ul>';
        return html;
    }

    elements.sidebarContent.innerHTML = `<div class="file-tree">${buildTreeHtml(fileSystem)}</div>`;

    // Add click handlers for files
    elements.sidebarContent.querySelectorAll('.file').forEach(fileRow => {
        fileRow.addEventListener('click', (e) => {
            e.stopPropagation();
            elements.sidebarContent.querySelectorAll('.tree-row').forEach(r => r.classList.remove('selected'));
            fileRow.classList.add('selected');
            const fileName = fileRow.getAttribute('data-file');
            const fullPath = fileRow.getAttribute('data-fullpath');
            openFileTabWithPath(fileName, fullPath, true);
        });
    });

    // Add click handlers for folders
    elements.sidebarContent.querySelectorAll('.folder').forEach(folderRow => {
        folderRow.addEventListener('click', (e) => {
            e.stopPropagation();
            const container = folderRow.closest('.folder-container');
            if (container) {
                container.classList.toggle('collapsed');
            }
        });
    });
}

/**
 * Open a file tab with full path support
 */
function openFileTabWithPath(fileName, fullPath, shouldSwitch = true) {
    if (!arenaState.generatedFiles[fileName]) {
        // Check srcFileContents with full path
        if (arenaState.srcFileContents && arenaState.srcFileContents[fullPath]) {
            arenaState.generatedFiles[fileName] = arenaState.srcFileContents[fullPath];
        } else if (arenaState.srcFileContents) {
            // Try to find by filename only
            for (const path in arenaState.srcFileContents) {
                if (path.endsWith(fileName)) {
                    arenaState.generatedFiles[fileName] = arenaState.srcFileContents[path];
                    break;
                }
            }
        }
        // Fallback to mock
        if (!arenaState.generatedFiles[fileName]) {
            arenaState.generatedFiles[fileName] = getMockFileContent(fileName);
        }
    }
    addCodeTab(fileName, shouldSwitch);
}

// ============================================
// Tab Management
// ============================================
export function switchMainTab(tabId) {
    arenaState.activeMainTab = tabId;

    // Update Tab UI
    const allTabs = elements.mainTabs?.querySelectorAll('.content-tab');
    allTabs?.forEach(t => t.classList.remove('active'));
    const activeTab = elements.mainTabs?.querySelector(`[data-tab="${tabId}"]`);
    if (activeTab) activeTab.classList.add('active');

    // View Switching
    if (!arenaState.isSplitView) {
        if (tabId === 'gemini-main') {
            elements.promptContainer?.classList.remove('hidden');
            elements.unifiedCodeContainer?.classList.add('hidden');
        } else {
            elements.promptContainer?.classList.add('hidden');
            elements.unifiedCodeContainer?.classList.remove('hidden');
            renderCodeDisplay(tabId);
        }
    } else {
        if (tabId !== 'gemini-main') {
            renderCodeDisplay(tabId);
        }
    }
}

export function switchOutputTab(tabName) {
    arenaState.activeOutputTab = tabName;
    document.querySelectorAll('#outputTabs .content-tab').forEach(tab => {
        tab.classList.toggle('active', tab.dataset.tab === tabName);
    });
    renderOutputDisplay();
}

function addCodeTab(fileName, shouldSwitch = true) {
    const existingTab = elements.mainTabs?.querySelector(`[data-tab="${fileName}"]`);
    if (existingTab) {
        if (shouldSwitch) switchMainTab(fileName);
        return;
    }

    const tab = document.createElement('button');
    tab.className = 'content-tab';
    tab.dataset.tab = fileName;
    tab.innerHTML = `
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
            <path d="M13.1748 2C13.4415 2 13.6958 2.05039 13.9375 2.15039C14.1791 2.25039 14.3919 2.3919 14.5752 2.5752L19.4248 7.4248C19.6081 7.6081 19.7496 7.82089 19.8496 8.0625C19.9496 8.30417 20 8.55853 20 8.8252V20C20 20.55 19.8038 21.0204 19.4121 21.4121C19.0204 21.8038 18.55 22 18 22H6C5.45 22 4.97956 21.8038 4.58789 21.4121C4.19622 21.0204 4 20.55 4 20V4C4 3.45 4.19622 2.97956 4.58789 2.58789C4.97956 2.19622 5.45 2 6 2H13.1748ZM6 20H18V9H14C13.7167 9 13.4788 8.90456 13.2871 8.71289C13.0954 8.52122 13 8.28333 13 8V4H6V20ZM14.0889 11.0137C14.2368 11.0137 14.3584 11.0628 14.4541 11.1611L16.8564 13.6279C16.9086 13.6815 16.946 13.7393 16.9678 13.8018C16.9895 13.8642 17 13.9315 17 14.0029C17 14.0743 16.9895 14.1416 16.9678 14.2041C16.946 14.2667 16.9087 14.3253 16.8564 14.3789L14.4541 16.8457C14.3497 16.9528 14.228 17.0044 14.0889 17C13.9497 16.9955 13.828 16.9392 13.7236 16.832C13.6192 16.7248 13.5664 16.5976 13.5664 16.4502C13.5664 16.3027 13.6192 16.1756 13.7236 16.0684L15.7471 13.9902L13.7236 11.9121C13.6279 11.8138 13.5801 11.6881 13.5801 11.5361C13.5801 11.3843 13.6279 11.2594 13.7236 11.1611C13.8194 11.0629 13.9409 11.0137 14.0889 11.0137ZM9.91797 11C10.0615 11.0001 10.1857 11.0539 10.29 11.1611C10.3943 11.2683 10.4463 11.3956 10.4463 11.543C10.4463 11.6903 10.3943 11.8176 10.29 11.9248L8.25293 14.0166L10.2764 16.0947C10.372 16.193 10.4198 16.318 10.4199 16.4697C10.4199 16.6217 10.3721 16.7474 10.2764 16.8457C10.1807 16.9438 10.0589 16.9932 9.91113 16.9932C9.76331 16.9931 9.64159 16.9439 9.5459 16.8457L7.14355 14.3789C7.09134 14.3253 7.05398 14.2667 7.03223 14.2041C7.01054 14.1416 7 14.0743 7 14.0029C7.00003 13.9315 7.0105 13.8642 7.03223 13.8018C7.05398 13.7393 7.09143 13.6815 7.14355 13.6279L9.5459 11.1611C9.65034 11.0539 9.77437 11 9.91797 11Z" fill="currentColor"/>
        </svg>
        <span>${fileName}</span>
        <span class="close-tab" title="Close tab">
            <svg width="16" height="16" viewBox="0 0 16 16" fill="none" xmlns="http://www.w3.org/2000/svg">
                <path d="M8.00003 8.93331L4.73337 12.2C4.61114 12.3222 4.45559 12.3833 4.2667 12.3833C4.07781 12.3833 3.92225 12.3222 3.80003 12.2C3.67781 12.0778 3.6167 11.9222 3.6167 11.7333C3.6167 11.5444 3.67781 11.3889 3.80003 11.2666L7.0667 7.99997L3.80003 4.7333C3.67781 4.61108 3.6167 4.45553 3.6167 4.26664C3.6167 4.07775 3.67781 3.92219 3.80003 3.79997C3.92225 3.67775 4.07781 3.61664 4.2667 3.61664C4.45559 3.61664 4.61114 3.67775 4.73337 3.79997L8.00003 7.06664L11.2667 3.79997C11.3889 3.67775 11.5445 3.61664 11.7334 3.61664C11.9223 3.61664 12.0778 3.67775 12.2 3.79997C12.3223 3.92219 12.3834 4.07775 12.3834 4.26664C12.3834 4.45553 12.3223 4.61108 12.2 4.7333L8.93337 7.99997L12.2 11.2666C12.3223 11.3889 12.3834 11.5444 12.3834 11.7333C12.3834 11.9222 12.3223 12.0778 12.2 12.2C12.0778 12.3222 11.9223 12.3833 11.7334 12.3833C11.5445 12.3833 11.3889 12.3222 11.2667 12.2L8.00003 8.93331Z" fill="#767676"/>
            </svg>
        </span>`;

    tab.addEventListener('click', (e) => {
        if (e.target.closest('.close-tab')) {
            e.stopPropagation();
            removeCodeTab(fileName);
        } else {
            switchMainTab(fileName);
        }
    });

    elements.mainTabs?.appendChild(tab);
    if (shouldSwitch) switchMainTab(fileName);
}

export function openFileTab(fileName, shouldSwitch = true) {
    if (!arenaState.generatedFiles[fileName]) {
        // First check if we have real content from srcContents API
        if (arenaState.srcFileContents) {
            // Find the file in srcFileContents (might be nested path)
            for (const path in arenaState.srcFileContents) {
                if (path.endsWith(fileName) || path === fileName) {
                    arenaState.generatedFiles[fileName] = arenaState.srcFileContents[path];
                    break;
                }
            }
        }
        // Fallback to mock if not found
        if (!arenaState.generatedFiles[fileName]) {
            arenaState.generatedFiles[fileName] = getMockFileContent(fileName);
        }
    }
    addCodeTab(fileName, shouldSwitch);
}

function removeCodeTab(fileName) {
    const tab = elements.mainTabs?.querySelector(`[data-tab="${fileName}"]`);
    if (tab) {
        tab.remove();
        const remainingFileTabs = elements.mainTabs?.querySelectorAll('.content-tab:not(#geminiTabBtn)');

        if (remainingFileTabs?.length === 0 && arenaState.isSplitView) {
            disableSplitMode();
        } else if (arenaState.activeMainTab === fileName) {
            if (remainingFileTabs?.length > 0) {
                switchMainTab(remainingFileTabs[remainingFileTabs.length - 1].dataset.tab);
            } else {
                switchMainTab('gemini-main');
            }
        }
    }
}

// ============================================
// Code Display
// ============================================
function renderCodeDisplay(fileName) {
    const code = arenaState.generatedFiles[fileName] || '';
    const escapedCode = escapeHtml(code);

    if (elements.unifiedCodeDisplay) {
        elements.unifiedCodeDisplay.innerHTML = escapedCode;
    }
    if (elements.splitCodeDisplay) {
        elements.splitCodeDisplay.innerHTML = escapedCode;
    }
}

export function renderOutputDisplay() {
    if (!elements.outputDisplay) return;

    elements.outputDisplay.className = 'code-display';

    if (arenaState.activeOutputTab === 'response') {
        elements.outputDisplay.innerHTML = `<pre>${escapeHtml(arenaState.geminiResponse || '> Waiting for response...')}</pre>`;
    } else {
        elements.outputDisplay.innerHTML = `<pre>${escapeHtml(arenaState.buildLog)}</pre>`;
        if (arenaState.buildLog && (arenaState.buildLog.includes('[ERROR]') || arenaState.buildLog.includes('FAILURE'))) {
            elements.outputDisplay.classList.add('log-error');
        } else if (arenaState.buildLog && arenaState.buildLog.includes('BUILD SUCCESS')) {
            elements.outputDisplay.classList.add('log-success');
        }
    }

    elements.outputDisplay.scrollTop = elements.outputDisplay.scrollHeight;
}

function escapeHtml(text) {
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
}


// ============================================
// Split View Management
// ============================================
export function enableSplitMode() {
    if (arenaState.isSplitView) return;
    arenaState.isSplitView = true;

    elements.geminiTabBtn?.classList.add('hidden');
    elements.rightSplitPanel?.appendChild(elements.geminiInterface);
    elements.geminiInterface?.classList.remove('hidden');
    elements.promptContainer?.classList.remove('hidden');
    elements.unifiedCodeContainer?.classList.add('hidden');
    elements.rightSplitPanel?.classList.add('active');
    elements.verticalResizeHandle?.classList.add('active');
    elements.splitLeftCodeContainer?.classList.remove('hidden');

    const fileTabs = elements.mainTabs?.querySelectorAll('.content-tab:not(#geminiTabBtn)');
    if (fileTabs?.length > 0) {
        switchMainTab(fileTabs[0].dataset.tab);
    }
}

export function disableSplitMode() {
    if (!arenaState.isSplitView) return;
    arenaState.isSplitView = false;

    elements.mainPanel?.insertBefore(elements.geminiInterface, elements.splitLeftCodeContainer);
    elements.rightSplitPanel?.classList.remove('active');
    elements.verticalResizeHandle?.classList.remove('active');
    elements.splitLeftCodeContainer?.classList.add('hidden');
    elements.geminiTabBtn?.classList.remove('hidden');
    switchMainTab('gemini-main');
}

// ============================================
// Status Bar Updates
// ============================================
export function updateStatusBars() {
    // Use real data from arenaState if available
    // Only let mock handle it if we have no real data
    const data = arenaState.arenaData;
    if (!data && window.statusBarMock) return;
    if (!data) return;

    // Bar 1: Current Score
    if (elements.currentScore) {
        elements.currentScore.textContent = `${(data.score || 0).toLocaleString()} pts`;
    }

    // Bar 2: Time Elapsed (uses real-time tracking from state-manager logic)
    // NEW: Uses getProblemBonusTimerValue() for real-time accuracy
    const maxTime = data.cMaxProblemSpeed || 3000;
    const timeRemaining = getProblemBonusTimerValue();
    const timePercent = Math.max((timeRemaining / maxTime) * 100, 0);

    if (elements.timeProgress) {
        elements.timeProgress.style.width = `${timePercent}%`;
        let timeColor = 'green';
        if (timePercent <= 15) timeColor = 'red';
        else if (timePercent <= 50) timeColor = 'yellow';
        elements.timeProgress.className = `progress-bar ${timeColor}`;
    }
    if (elements.timeValue) {
        const displayTimeRemaining = Math.max(Math.floor(timeRemaining), 0);
        elements.timeValue.innerHTML = `${displayTimeRemaining} s <span class="text-muted">/ ${maxTime} s</span>`;
    }

    // Check for contest end
    if (timeRemaining <= 0 && arenaState.isContestActive) {
        handleContestEnd();
    }

    // Bar 3: Prompts Left
    const promptsUsed = data.promptsUsed || 0;
    const maxPrompts = data.cMaxPrompts || 5;
    const promptsLeft = maxPrompts - promptsUsed;
    const promptsPercent = (promptsLeft / maxPrompts) * 100;

    if (elements.promptsProgress) {
        elements.promptsProgress.style.width = `${promptsPercent}%`;
        let promptsColor = 'green';
        if (promptsPercent <= 20) promptsColor = 'red';
        else if (promptsPercent <= 50) promptsColor = 'yellow';
        elements.promptsProgress.className = `progress-bar ${promptsColor}`;
    }
    if (elements.promptsValue) {
        elements.promptsValue.innerHTML = `${promptsLeft} <span class="text-muted">/ ${maxPrompts}</span>`;
    }

    // Disable Generate button when out of prompts
    if (elements.generateBtn) {
        if (promptsLeft <= 0) {
            elements.generateBtn.disabled = true;
            elements.generateBtn.title = 'No prompts remaining';
        } else if (arenaState.isContestActive && !arenaState.isGenerating) {
            // Re-enable if prompts available and not currently generating
            elements.generateBtn.disabled = false;
            elements.generateBtn.title = '';
        }
    }

    // Bar 4: Prompt Speed (uses real-time tracking from state-manager logic)
    // NEW: Uses getPromptBonusTimerValue() for real-time accuracy
    const maxPromptSpeed = data.cMaxPromptSpeed || 180;
    const speedRemaining = getPromptBonusTimerValue();
    const speedPercent = Math.max((speedRemaining / maxPromptSpeed) * 100, 0);

    if (elements.speedProgress) {
        elements.speedProgress.style.width = `${speedPercent}%`;
        let speedColor = 'green';
        if (speedPercent <= 15) speedColor = 'red';
        else if (speedPercent <= 50) speedColor = 'yellow';
        elements.speedProgress.className = `progress-bar ${speedColor}`;
    }
    if (elements.speedValue) {
        const displaySpeedRemaining = Math.max(speedRemaining, 0);
        elements.speedValue.textContent = `${displaySpeedRemaining.toFixed(1)} s`;
    }

    // Bar 5: Accuracy
    const accuracy = data.currentAccuracy || 0;
    if (elements.accuracyProgress) {
        elements.accuracyProgress.style.width = `${accuracy}%`;
        let accuracyColor = 'red';
        if (accuracy >= 90) accuracyColor = 'green';
        else if (accuracy >= 50) accuracyColor = 'yellow';
        elements.accuracyProgress.className = `progress-bar ${accuracyColor}`;
    }
    if (elements.accuracyValue) {
        elements.accuracyValue.textContent = `${accuracy}%`;
    }
}

// ============================================
// Contest End Handling
// ============================================
export function handleContestEnd() {
    if (!arenaState.isContestActive) return;
    arenaState.isContestActive = false;

    elements.contestEndBanner?.classList.add('active');

    if (elements.generateBtn) elements.generateBtn.disabled = true;
    if (elements.testBtn) elements.testBtn.disabled = true;
    if (elements.submitBtn) elements.submitBtn.disabled = true;
    if (elements.promptInput) elements.promptInput.disabled = true;

    if (arenaState.timerInterval) clearInterval(arenaState.timerInterval);

    arenaState.buildLog += `\n[${new Date().toLocaleTimeString()}] SYSTEM: Contest time expired. Prompt submission and execution disabled.\n`;

    if (arenaState.activeOutputTab === 'buildlog') {
        renderOutputDisplay();
    }

    showAlert('Contest time has expired. Review mode active.');
}

// ============================================
// API Integration - Generate
// ============================================
export async function handleGenerate() {
    if (!arenaState.isContestActive) {
        showAlert('Contest has ended. Cannot generate output.');
        return;
    }

    // Check if user has prompts remaining
    const data = arenaState.arenaData || {};
    const promptsUsed = data.promptsUsed || 0;
    const maxPrompts = data.cMaxPrompts || 5;
    if (promptsUsed >= maxPrompts) {
        showAlert('No prompts remaining. You have used all available prompts.');
        return;
    }

    const promptText = elements.promptInput?.value?.trim();
    if (!promptText) {
        showAlert('Please enter a prompt');
        return;
    }

    // Disable buttons during generation
    if (elements.generateBtn) elements.generateBtn.disabled = true;
    if (elements.testBtn) elements.testBtn.disabled = true;
    if (elements.submitBtn) elements.submitBtn.disabled = true;

    if (elements.generateIcon) {
        elements.generateIcon.innerHTML = '<div class="spinner"></div>';
    }

    arenaState.buildLog += `\n[${new Date().toLocaleTimeString()}] Generating output based on prompt...\n`;
    renderOutputDisplay();

    try {
        let result;

        // Try real API first
        if (arenaState.contestId && arenaState.userId) {
            try {
                const url = `contestant/contests/${arenaState.contestId}/users/${arenaState.userId}/prompt`;
                const response = await callApi('POST', url, promptText);

                if (response && response.reply) {
                    // Real API response
                    if (response.arenaState) {
                        arenaState.arenaData = response.arenaState;
                    }

                    arenaState.geminiResponse = response.reply.text || "Generation successful.";

                    if (response.reply.artifacts) {
                        for (const fileName in response.reply.artifacts) {
                            arenaState.generatedFiles[fileName] = response.reply.artifacts[fileName];
                            openFileTab(fileName, false);
                        }
                    }

                    arenaState.buildLog += `[${new Date().toLocaleTimeString()}] Generation complete via API.\n`;
                    updateStatusBars();
                    switchOutputTab('response');
                    showAlert('Code generated successfully!');
                    return;
                }
            } catch (apiError) {
                console.log('Real API failed, falling back to mock:', apiError.message);
            }
        }

        // Fallback to mock
        result = generateMockGeminiResponse(promptText);

        let cleanResult = result.replace(/```json/g, '').replace(/```/g, '').trim();
        let parsed;
        try {
            parsed = JSON.parse(cleanResult);
        } catch (e) {
            parsed = { files: [{ name: "Generated.java", content: result }] };
        }

        arenaState.geminiResponse = "Generation successful. Files created:\n" + parsed.files.map(f => `- ${f.name}`).join('\n');

        parsed.files.forEach(file => {
            arenaState.generatedFiles[file.name] = file.content;
            openFileTab(file.name, false);
        });

        arenaState.buildLog += `[${new Date().toLocaleTimeString()}] Generation complete.\n`;

        // Update mock state - call status bar mock to decrement prompts
        if (arenaState.arenaData) {
            arenaState.arenaData.promptsUsed++;
            arenaState.arenaData.asOfMillisSincePrompt = 0;
        }
        // Also update the status bar mock system if it's running
        if (window.statusBarMock) {
            window.statusBarMock.usePrompt();
        }

        updateStatusBars();
        switchOutputTab('response');
        showAlert('Code generated successfully!');

    } catch (error) {
        arenaState.buildLog += `[${new Date().toLocaleTimeString()}] Error: ${error.message}\n`;
        showAlert('Generation failed: ' + error.message);
        arenaState.geminiResponse = "Error: " + error.message;
        switchOutputTab('buildlog');
    } finally {
        if (arenaState.isContestActive) {
            if (elements.generateBtn) elements.generateBtn.disabled = false;
            if (elements.testBtn) elements.testBtn.disabled = false;
            if (elements.submitBtn) elements.submitBtn.disabled = false;
        }

        if (elements.generateIcon) {
            elements.generateIcon.innerHTML = `<svg width="24" height="24" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg"><path d="M18.4409 7.05667L11.1614 18.0979C11.0006 18.332 10.7794 18.4519 10.4978 18.4575C10.2162 18.4632 9.9949 18.3453 9.83386 18.104L4.12422 9.5491C3.96317 9.3078 3.93927 9.05821 4.05252 8.80032C4.16576 8.54243 4.36134 8.38415 4.63925 8.32549L17.6284 5.83923C17.9831 5.77688 18.2556 5.88828 18.446 6.17345C18.6363 6.45861 18.6346 6.75302 18.4409 7.05667ZM10.4912 16.2385L16.0933 7.7436L6.09917 9.6578L7.63638 11.9611L12.2436 10.3129L8.95399 13.9353L10.4912 16.2385Z" fill="#0B3D56"/></svg>`;
        }

        renderOutputDisplay();
    }
}


// ============================================
// API Integration - Test
// ============================================
export async function handleTest() {
    if (!arenaState.isContestActive) {
        showAlert('Contest has ended.');
        return;
    }

    if (elements.testBtn) elements.testBtn.disabled = true;
    const originalBtnContent = elements.testBtn?.innerHTML;
    if (elements.testBtn) {
        elements.testBtn.innerHTML = '<div class="spinner"></div><span>Running Tests...</span>';
    }

    switchOutputTab('buildlog');

    const timestamp = new Date().toLocaleTimeString();
    arenaState.buildLog += `\n[${timestamp}] Executing Maven Goal: test\n`;
    renderOutputDisplay();

    try {
        // Try real API first
        if (arenaState.contestId && arenaState.userId && Object.keys(arenaState.generatedFiles).length > 0) {
            try {
                const aiReply = {
                    text: arenaState.geminiResponse || "Generated code",
                    artifacts: arenaState.generatedFiles
                };

                const url = `contestant/contests/${arenaState.contestId}/users/${arenaState.userId}/test`;
                const response = await callApi('POST', url, aiReply);

                if (response) {
                    if (response.arenaState) {
                        arenaState.arenaData = response.arenaState;
                    }
                    if (response.problemState) {
                        arenaState.problemState = response.problemState;
                    }
                    if (response.output && response.output.output) {
                        arenaState.buildLog += response.output.output.join('\n');
                    }

                    const testsPassed = response.output?.testsPassed || 0;
                    const testsFailed = response.output?.testsFailed || 0;

                    arenaState.buildLog += `\n[${new Date().toLocaleTimeString()}] Tests Passed: ${testsPassed}, Failed: ${testsFailed}\n`;

                    updateStatusBars();

                    if (testsFailed > 0) {
                        showAlert(`Build Failed. Tests Passed: ${testsPassed}, Failed: ${testsFailed}`);
                    } else {
                        showAlert(`Build Success! All ${testsPassed} tests passed.`);
                    }
                    return;
                }
            } catch (apiError) {
                console.log('Real API test failed, falling back to mock:', apiError.message);
            }
        }

        // Fallback to mock build output
        await simulateDelay(800);
        arenaState.buildLog += `[INFO] Scanning for projects...\n`;
        arenaState.buildLog += `[INFO] \n`;
        arenaState.buildLog += `[INFO] ----------------< com.example:algorithm-challenge >----------------\n`;
        arenaState.buildLog += `[INFO] Building algorithm-challenge 1.0-SNAPSHOT\n`;
        renderOutputDisplay();

        await simulateDelay(800);
        arenaState.buildLog += `[INFO] --- maven-compiler-plugin:3.8.0:compile (default-compile) @ algorithm-challenge ---\n`;
        arenaState.buildLog += `[INFO] Compiling 1 source file to /target/classes\n`;
        renderOutputDisplay();

        await simulateDelay(1200);
        const mockResult = generateMockBuildOutput();
        arenaState.buildLog += mockResult.output;

        if (arenaState.arenaData) {
            arenaState.arenaData.currentAccuracy = mockResult.accuracy;
        }
        // Also update the status bar mock system if it's running
        if (window.statusBarMock) {
            window.statusBarMock.runTest(mockResult.accuracy);
        }

        updateStatusBars();

        if (mockResult.failedTests > 0) {
            showAlert(`Build Failed. Accuracy: ${mockResult.accuracy}%`);
        } else {
            showAlert(`Build Success! Accuracy: ${mockResult.accuracy}%`);
        }

    } catch (e) {
        arenaState.buildLog += `[ERROR] Unexpected error: ${e.message}\n`;
        showAlert('Test execution failed: ' + e.message);
    } finally {
        if (elements.testBtn) {
            elements.testBtn.disabled = false;
            elements.testBtn.innerHTML = originalBtnContent || '<span>Test Code</span>';
        }
        renderOutputDisplay();
    }
}

// ============================================
// API Integration - Submit
// ============================================
export async function handleSubmit() {
    if (!arenaState.isContestActive) {
        showAlert('Contest has ended.');
        return;
    }

    if (elements.submitBtn) elements.submitBtn.disabled = true;

    arenaState.buildLog += `\n[${new Date().toLocaleTimeString()}] Submitting final solution...\n`;
    switchOutputTab('buildlog');
    renderOutputDisplay();

    try {
        // Try real API first
        if (arenaState.contestId && arenaState.userId) {
            try {
                const url = `contestant/contests/${arenaState.contestId}/users/${arenaState.userId}/submit`;
                const response = await callApi('POST', url);

                if (response) {
                    if (response.arenaState) {
                        arenaState.arenaData = response.arenaState;
                    }
                    if (response.problemState) {
                        arenaState.problemState = response.problemState;
                    }
                    if (response.permanentState) {
                        arenaState.permanentState = response.permanentState;
                    }

                    const finalScore = response.arenaState?.score || 0;
                    arenaState.buildLog += `[${new Date().toLocaleTimeString()}] Submission successful!\nFinal score: ${finalScore.toLocaleString()} pts\n`;

                    updateStatusBars();
                    showAlert(`Solution submitted successfully! Final score: ${finalScore.toLocaleString()} pts`);
                    return;
                }
            } catch (apiError) {
                console.log('Real API submit failed, falling back to mock:', apiError.message);
            }
        }

        // Fallback to mock
        await simulateDelay(1000);
        const finalScore = arenaState.arenaData?.score || mockArenaState.score;
        arenaState.buildLog += `[${new Date().toLocaleTimeString()}] Submission successful!\nFinal score: ${finalScore.toLocaleString()} pts\n`;
        showAlert(`Solution submitted successfully! Final score: ${finalScore.toLocaleString()} pts`);

    } catch (error) {
        arenaState.buildLog += `[ERROR] Submission failed: ${error.message}\n`;
        showAlert('Submission failed: ' + error.message);
    } finally {
        if (elements.submitBtn) elements.submitBtn.disabled = false;
        renderOutputDisplay();
    }
}

// ============================================
// Registration Handler
// ============================================
export async function handleRegister(isJoin = false) {
    const contestId = elements.contestIdInput?.value?.trim();
    const userId = elements.userIdInput?.value?.trim();

    if (!contestId || !userId) {
        showAlert('Please enter both Contest ID and User ID');
        return;
    }

    arenaState.contestId = contestId;
    arenaState.userId = userId;

    // Update username display in header
    updateHeaderUsername(userId);

    // Try real API registration
    try {
        const url = `admin/contests/${contestId}/users/${userId}/register`;
        await callApi('POST', url, null, true); // silent mode
        console.log('Registered via real API');
    } catch (apiError) {
        console.log('Real API registration failed, using mock:', apiError.message);
    }

    // Load contest data using state.js loadAllContestantStates
    try {
        await loadAllContestantStates(contestId, userId);
        console.log('Loaded contest data via loadAllContestantStates');

        // Copy data from state module to arenaState
        if (state.arenaState) {
            arenaState.arenaData = state.arenaState;
            arenaState.serverArenaStateFetchedAt = state.serverArenaStateFetchedAt;
            arenaState.serverAsOfMillisSinceStart = state.serverAsOfMillisSinceStart || 0;
            arenaState.serverAsOfMillisSincePrompt = state.serverAsOfMillisSincePrompt || 0;
        }
        if (state.problemMetadata) {
            arenaState.problemMetadata = state.problemMetadata;
        }
        if (state.problemState) {
            arenaState.problemState = state.problemState;
        }
        if (state.permanentState) {
            arenaState.permanentState = state.permanentState;
        }
        if (state.projectStructure) {
            arenaState.projectStructure = state.projectStructure;
        }
    } catch (e) {
        console.log('loadAllContestantStates failed:', e.message);
    }

    // Fallback to mock data if arenaData not loaded
    if (USE_FALLBACK && !arenaState.arenaData) {
        console.log('Using mock arena state');
        arenaState.arenaData = { ...mockArenaState };
        arenaState.serverArenaStateFetchedAt = Date.now();
        arenaState.serverAsOfMillisSinceStart = mockArenaState.asOfMillisSinceStart || 0;
        arenaState.serverAsOfMillisSincePrompt = mockArenaState.asOfMillisSincePrompt || 0;
    }

    if (USE_FALLBACK && !arenaState.problemMetadata) {
        console.log('Using mock problem metadata');
        arenaState.problemMetadata = { ...mockProblemMetadata };
    }

    if (USE_FALLBACK && (!arenaState.fileSystem || arenaState.fileSystem.length === 0)) {
        console.log('Using mock file system');
        arenaState.fileSystem = [...mockFileSystem];
    }

    arenaState.isContestActive = true;

    if (elements.problemName) {
        const problemTitle = arenaState.problemMetadata?.problemName || contestId;
        elements.problemName.textContent = `• ${problemTitle}`;
    }

    showArena();
    updateStatusBars();
    renderSidebarContent();
    showAlert(isJoin ? 'Joined contest successfully!' : 'Registered successfully!');

    // Start timer
    if (arenaState.timerInterval) clearInterval(arenaState.timerInterval);
    arenaState.timerInterval = setInterval(() => {
        if (arenaState.isContestActive && arenaState.arenaData) {
            arenaState.arenaData.asOfMillisSinceStart += 1000;
            arenaState.arenaData.asOfMillisSincePrompt += 1000;
            updateStatusBars();
        }
    }, 1000);
}

/**
 * Enter arena from dashboard row click
 * Uses mock data for now since we don't have real API data per contest
 * @param {object} contest - Contest data from dashboardData
 */
async function enterArenaFromDashboard(contest) {
    arenaState.contestId = contest.id;
    arenaState.userId = 'dashboard-user'; // Mock user ID

    // Update username display in header
    updateHeaderUsername(arenaState.userId);

    // Use mock data for arena
    arenaState.arenaData = { ...mockArenaState };
    arenaState.serverArenaStateFetchedAt = Date.now();
    arenaState.serverAsOfMillisSinceStart = mockArenaState.asOfMillisSinceStart || 0;
    arenaState.serverAsOfMillisSincePrompt = mockArenaState.asOfMillisSincePrompt || 0;
    arenaState.problemMetadata = { ...mockProblemMetadata, problemName: contest.title };
    arenaState.fileSystem = [...mockFileSystem];

    arenaState.isContestActive = true;

    if (elements.problemName) {
        elements.problemName.textContent = `• ${contest.title}`;
    }

    showArena();
    updateStatusBars();
    renderSidebarContent();

    // Apply view-only mode if needed
    applyViewOnlyMode();

    // Show appropriate message
    if (arenaState.isViewOnly) {
        showAlert('View-only mode: You can browse but cannot submit.');
    } else {
        showAlert('Arena ready!');
    }

    // Start timer only if not view-only
    if (!arenaState.isViewOnly) {
        if (arenaState.timerInterval) clearInterval(arenaState.timerInterval);
        arenaState.timerInterval = setInterval(() => {
            if (arenaState.isContestActive && arenaState.arenaData) {
                arenaState.arenaData.asOfMillisSinceStart += 1000;
                arenaState.arenaData.asOfMillisSincePrompt += 1000;
                updateStatusBars();
            }
        }, 1000);
    }
}

/**
 * Apply view-only mode to arena UI
 * Disables Generate, Test, Submit buttons and prompt input
 */
function applyViewOnlyMode() {
    if (arenaState.isViewOnly) {
        // Disable action buttons
        if (elements.generateBtn) {
            elements.generateBtn.disabled = true;
            elements.generateBtn.title = 'View-only mode';
        }
        if (elements.testBtn) {
            elements.testBtn.disabled = true;
            elements.testBtn.title = 'View-only mode';
        }
        if (elements.submitBtn) {
            elements.submitBtn.disabled = true;
            elements.submitBtn.title = 'View-only mode';
        }

        // Disable prompt input
        if (elements.promptInput) {
            elements.promptInput.disabled = true;
            elements.promptInput.placeholder = 'View-only mode - prompts disabled';
        }

        // Add view-only indicator to header
        if (elements.problemName) {
            elements.problemName.innerHTML += ' <span class="view-only-badge">(View Only)</span>';
        }
    } else {
        // Enable action buttons
        if (elements.generateBtn) {
            elements.generateBtn.disabled = false;
            elements.generateBtn.title = '';
        }
        if (elements.testBtn) {
            elements.testBtn.disabled = false;
            elements.testBtn.title = '';
        }
        if (elements.submitBtn) {
            elements.submitBtn.disabled = false;
            elements.submitBtn.title = '';
        }

        // Enable prompt input
        if (elements.promptInput) {
            elements.promptInput.disabled = false;
            elements.promptInput.placeholder = 'Enter your prompt here...';
        }
    }
}

/**
 * Convert flat file paths to tree structure
 * @param {string[]} paths - Array of file paths like ["src/main/File.java", "pom.xml"]
 * @returns {Array} Tree structure for rendering
 */
function convertPathsToTree(paths) {
    const root = [];

    paths.forEach(path => {
        const parts = path.split('/');
        let currentLevel = root;

        parts.forEach((part, index) => {
            const isFile = index === parts.length - 1;
            let existing = currentLevel.find(item => item.name === part);

            if (!existing) {
                existing = {
                    name: part,
                    type: isFile ? 'file' : 'folder',
                    children: isFile ? undefined : []
                };
                currentLevel.push(existing);
            }

            if (!isFile) {
                currentLevel = existing.children;
            }
        });
    });

    return root;
}

// ============================================
// Fetch Current Contest (Silent - no alerts on failure)
// ============================================
export async function fetchCurrentContest() {
    try {
        // Use fetch directly to avoid alert on 404
        const API_BASE_URL = getApiBaseUrl();
        const response = await fetch(`${API_BASE_URL}contestant/contests/current`, {
            method: 'GET',
            headers: { 'Accept': 'application/json' }
        });

        if (response.ok) {
            const data = await response.json();
            if (data && data.contestName) {
                if (elements.contestIdInput) {
                    elements.contestIdInput.value = data.contestName;
                }
                return data;
            }
        }
        // Silently handle 404 - no contest exists yet
        console.log('No current contest found (this is normal if no contest created yet)');
    } catch (e) {
        console.log('Could not fetch current contest:', e.message);
    }
    return null;
}

// Helper to get API base URL
function getApiBaseUrl() {
    const { protocol, host, pathname } = window.location;
    const lastSlashIndex = pathname.lastIndexOf('/');
    const contextPath = lastSlashIndex > 0 ? pathname.substring(0, lastSlashIndex) : '';
    return `${protocol}//${host}${contextPath}/api/`;
}


// ============================================
// Resize Handlers
// ============================================
function initDrag(moveHandler, cursorType) {
    return (e) => {
        e.preventDefault();
        document.body.classList.add(cursorType === 'row-resize' ? 'resizing-v' : 'resizing');

        const onMove = (evt) => moveHandler(evt);
        const onUp = () => {
            document.removeEventListener('mousemove', onMove);
            document.removeEventListener('mouseup', onUp);
            document.body.classList.remove('resizing');
            document.body.classList.remove('resizing-v');
        };

        document.addEventListener('mousemove', onMove);
        document.addEventListener('mouseup', onUp);
    };
}

export function initResizeHandlers() {
    // Left Sidebar Resize
    const leftHandle = elements.leftResizeHandle;
    const sidebar = elements.sidebar;

    if (leftHandle && sidebar) {
        leftHandle.addEventListener('mousedown', initDrag(e => {
            const mainContainer = document.querySelector('.main-container');
            if (!mainContainer) return;
            const newWidth = e.clientX - mainContainer.getBoundingClientRect().left;
            if (newWidth >= 250 && newWidth <= 600) {
                sidebar.style.width = `${newWidth}px`;
                localStorage.setItem('sidebarWidth', newWidth);
            }
        }, 'col-resize'));
    }

    // Vertical Split View Resize
    const splitHandle = elements.verticalResizeHandle;
    const rightPanel = elements.rightSplitPanel;
    const container = document.querySelector('.content-area');

    if (splitHandle && rightPanel && container) {
        splitHandle.addEventListener('mousedown', initDrag(e => {
            if (!arenaState.isSplitView) return;
            const containerRect = container.getBoundingClientRect();
            const widthPx = containerRect.right - e.clientX;
            const newWidthPercentage = (widthPx / containerRect.width) * 100;
            if (newWidthPercentage >= 15 && newWidthPercentage <= 85) {
                rightPanel.style.width = `${newWidthPercentage}%`;
                localStorage.setItem('verticalSplitWidth', newWidthPercentage);
            }
        }, 'col-resize'));
    }

    // Horizontal Resize (Top/Bottom Panes)
    const horizHandle = elements.horizontalResizeHandle;
    const bottomPane = elements.bottomPane;
    const geminiInterface = elements.geminiInterface;

    if (horizHandle && bottomPane && geminiInterface) {
        horizHandle.addEventListener('mousedown', initDrag(e => {
            const containerRect = geminiInterface.getBoundingClientRect();
            const heightPx = containerRect.bottom - e.clientY;
            const newHeightPercentage = (heightPx / containerRect.height) * 100;
            if (newHeightPercentage >= 10 && newHeightPercentage <= 80) {
                bottomPane.style.height = `${newHeightPercentage}%`;
                localStorage.setItem('topSectionHeight', newHeightPercentage);
            }
        }, 'row-resize'));
    }
}

// ============================================
// Drag & Drop for Split View
// ============================================
export function initDragDrop() {
    const geminiTab = elements.geminiTabBtn;
    const rightGeminiTab = elements.rightGeminiTabBtn;
    const mainPanel = elements.mainPanel;
    const mainTabs = elements.mainTabs;
    const overlay = elements.dropOverlay;

    // Drag from left to split
    if (geminiTab) {
        geminiTab.addEventListener('dragstart', (e) => {
            e.dataTransfer.setData('text/plain', 'gemini-tab');
            e.dataTransfer.effectAllowed = 'move';
        });
    }

    if (mainPanel && overlay) {
        mainPanel.addEventListener('dragover', (e) => {
            e.preventDefault();
            e.dataTransfer.dropEffect = 'move';
            if (!arenaState.isSplitView) {
                overlay.classList.add('active');
            }
        });

        mainPanel.addEventListener('dragleave', (e) => {
            if (e.relatedTarget && !mainPanel.contains(e.relatedTarget)) {
                overlay.classList.remove('active');
            }
        });

        mainPanel.addEventListener('drop', (e) => {
            e.preventDefault();
            overlay.classList.remove('active');
            const data = e.dataTransfer.getData('text/plain');
            if (data === 'gemini-tab' && !arenaState.isSplitView) {
                enableSplitMode();
            }
        });
    }

    // Drag from right to merge
    if (rightGeminiTab) {
        rightGeminiTab.addEventListener('dragstart', (e) => {
            e.dataTransfer.setData('text/plain', 'gemini-right-tab');
            e.dataTransfer.effectAllowed = 'move';
        });
    }

    if (mainTabs) {
        mainTabs.addEventListener('dragover', (e) => {
            e.preventDefault();
            e.dataTransfer.dropEffect = 'move';
            if (arenaState.isSplitView) {
                mainTabs.classList.add('drop-active');
            }
        });

        mainTabs.addEventListener('dragleave', () => {
            mainTabs.classList.remove('drop-active');
        });

        mainTabs.addEventListener('drop', (e) => {
            e.preventDefault();
            mainTabs.classList.remove('drop-active');
            const data = e.dataTransfer.getData('text/plain');
            if (data === 'gemini-right-tab') {
                disableSplitMode();
            }
        });
    }
}

// ============================================
// Horizontal Scroll for Tabs
// ============================================
export function initHorizontalScroll() {
    const tabContainers = document.querySelectorAll('.content-tabs');
    tabContainers.forEach(container => {
        container.addEventListener('wheel', (e) => {
            if (e.deltaY !== 0) {
                e.preventDefault();
                container.scrollLeft += e.deltaY;
            }
        });
    });
}

// ============================================
// Initialize All Event Listeners
// ============================================
export function initEventListeners() {
    // Theme
    safeAddEventListener(elements.themeToggle, 'click', toggleTheme);

    // Sidebar
    safeAddEventListener(elements.closeSidebar, 'click', toggleSidebar);
    safeAddEventListener(elements.openSidebarBtn, 'click', toggleSidebar);
    safeAddEventListener(elements.problemTab, 'click', () => switchLeftTab('problem'));
    safeAddEventListener(elements.structureTab, 'click', () => switchLeftTab('structure'));

    // Navigation
    safeAddEventListener(elements.registerNavBtn, 'click', showRegister);

    // Registration
    safeAddEventListener(elements.registerBtn, 'click', () => handleRegister(false));
    safeAddEventListener(elements.joinBtn, 'click', () => handleRegister(true));

    // Actions
    safeAddEventListener(elements.generateBtn, 'click', handleGenerate);
    safeAddEventListener(elements.testBtn, 'click', handleTest);
    safeAddEventListener(elements.submitBtn, 'click', handleSubmit);

    // Alert
    safeAddEventListener(elements.alertOk, 'click', hideAlert);
    safeAddEventListener(elements.alertModal, 'click', (e) => {
        if (e.target === elements.alertModal) hideAlert();
    });

    // Gemini Tab
    safeAddEventListener(elements.geminiTabBtn, 'click', () => switchMainTab('gemini-main'));

    // Character counter
    safeAddEventListener(elements.promptInput, 'input', (e) => {
        if (elements.charCounter) {
            elements.charCounter.textContent = `${e.target.value.length} chars`;
        }
    });

    // Main tabs click handler
    safeAddEventListener(elements.mainTabs, 'click', (e) => {
        const tab = e.target.closest('.content-tab');
        if (tab && !e.target.classList.contains('close-tab') && tab.id !== 'geminiTabBtn') {
            switchMainTab(tab.dataset.tab);
        }
    });

    // Output tabs
    safeAddEventListener(elements.outputTabs, 'click', (e) => {
        const tab = e.target.closest('.content-tab');
        if (tab) switchOutputTab(tab.dataset.tab);
    });

    // Dashboard Listeners
    safeAddEventListener(elements.dashboardBtn, 'click', showDashboard);
    safeAddEventListener(elements.dashboardThemeToggle, 'click', toggleTheme);
    safeAddEventListener(elements.joinBtn, 'click', showDashboard);
}

// ============================================
// Load Persistent Settings
// ============================================
export function loadPersistentSettings() {
    // Sidebar state
    const savedSidebarState = localStorage.getItem('sidebarOpen');
    if (savedSidebarState === 'false') toggleSidebar();

    // Sidebar width
    const savedSidebarWidth = localStorage.getItem('sidebarWidth');
    if (savedSidebarWidth && elements.sidebar) {
        elements.sidebar.style.width = `${savedSidebarWidth}px`;
    }

    // Left tab
    const savedLeftTab = localStorage.getItem('leftSidebarTab');
    if (savedLeftTab) {
        switchLeftTab(savedLeftTab);
    } else {
        renderSidebarContent();
    }

    // Bottom pane height (horizontal splitter)
    const savedTopHeight = localStorage.getItem('topSectionHeight');
    if (savedTopHeight && elements.bottomPane) {
        elements.bottomPane.style.height = `${savedTopHeight}%`;
    }

    // Vertical split panel width
    const savedVerticalSplit = localStorage.getItem('verticalSplitWidth');
    if (savedVerticalSplit && elements.rightSplitPanel) {
        elements.rightSplitPanel.style.width = `${savedVerticalSplit}%`;
    }
}

// ============================================
// Main Initialization
// ============================================
export function initArenaUI() {
    initElements();
    loadTheme();
    loadPersistentSettings();
    renderOutputDisplay();
    initResizeHandlers();
    initDragDrop();
    initHorizontalScroll();
    initEventListeners();

    // Try to fetch current contest
    fetchCurrentContest();

    console.log('Arena UI initialized');
}

// Auto-initialize when DOM is ready
if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', initArenaUI);
} else {
    initArenaUI();
}
