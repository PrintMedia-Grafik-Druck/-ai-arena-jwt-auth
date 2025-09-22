import { callApi } from './client.js';

export const state = {};
/*    isSidebarOpen: true,
    theme: 'dark',
    currentPage: 'register', // 'dashboard', 'admin', 'register' - Start on register page
    geminiOutput: {}, // Changed to empty object to be populated by problemMetadata.targetPaths
    activeTab: null, // Set to null initially
    isLoading: false,
    buildLog: '> Starting build process...',
    activeLeftTab: 'problem',
    arenaState: null, 
    problemState: null, 
    permanentState: null, 
    problemMetadata: null, 
    timeBonusCountdown: 0, 
    step: 'prompt', // 'prompt', 'test', 'submit'
    contestId: 'myContest', // Default contest ID
    userId: 'user1', // Default user ID for demonstration
    isUserRegistered: false, 
    registeredUserId: null,
    contestStartTime: null, // NEW: Will store epoch milliseconds for pre-contest countdown
    isContestActive: false, // NEW: Track if contest has started
    countdownIntervalId: null, // NEW: To store the interval ID for keeping UI refreshed

    // NEW: These store the server's relative `asOfMillis` values and the client's `Date.now()`
    // when `arenaState` was last fetched. This is key for accurate client-side countdowns.
    serverArenaStateFetchedAt: null, 
    serverAsOfMillisSinceStart: null,
    serverAsOfMillisSincePrompt: null
};*/

/**
 * Handles page navigation, showing only the active page.
 * @param {string} pageName The ID of the page to show ('dashboard', 'register').
 */
export function showPage(pageName, dashboardPage, registerPage) {
    state.currentPage = pageName;
	console.log(`rendering ${pageName}`);
	if (!dashboardPage) {
		console.log(`rendering ${pageName} and dashboardPage is null`);
	}
	if (!registerPage) {
		console.log(`rendering ${pageName} and registerPage is null`);
	}
    if (dashboardPage) {
		dashboardPage.classList.toggle('hidden', pageName !== 'dashboard' || !state.isUserRegistered); 
	}
    if (registerPage) {
		registerPage.classList.toggle('hidden', pageName !== 'register');
	}
} 

/**
         * Fetches the project structure for the current contest and updates the state.
         * @param {string} contestId The ID of the contest.
         */
        const fetchProjectStructure = async (contestId) => {
            if (!contestId) {
                console.error("No Contest ID provided for fetching project structure.");
                return;
            }

            const url = `admin/contests/${contestId}/srcContents`;
            try {
                // The API returns a flat map of file paths to content. We just need the keys.
                const data = await callApi('GET', url);
                const flatPaths = Object.keys(data);
				
                // Transform the flat paths into a nested tree structure for rendering
                const tree = {};
                flatPaths.forEach(path => {
					console.log('Found structure path: ', path);
                    let currentLevel = tree;
                    path.split('/').forEach(part => {
                        if (!currentLevel[part]) {
                            currentLevel[part] = {};
                        }
                        currentLevel = currentLevel[part];
                    });
                });
                
                state.projectStructure = tree;
            } catch (error) {
                console.error("Failed to fetch project structure:", error);
            }
        };

/**
 * Fetches all current states for the given user/contest.
 * This function now also updates the contestStartTime in state.
 */
export const loadAllContestantStates = async (contestId, userId) => {
    try {
        const arenaState = await callApi('GET', `contestant/contests/${contestId}/users/${userId}/arenaState`);
		console.log(`arena state: ${JSON.stringify(arenaState)}`);
        state.arenaState = arenaState;
        
        // Store the client's current time and the server's relative times
        state.serverArenaStateFetchedAt = Date.now();
        state.serverAsOfMillisSinceStart = arenaState ? arenaState.asOfMillisSinceStart : null;
        state.serverAsOfMillisSincePrompt = arenaState ? arenaState.asOfMillisSincePrompt : null;
		state.contestStartTime = state.serverArenaStateFetchedAt - state.serverAsOfMillisSinceStart;
		 
        // For pre-contest countdown, use contestLocalStartTime directly if it's an absolute epoch time
/*        if (arenaState && typeof arenaState.contestLocalStartTime === 'number' && arenaState.contestLocalStartTime > 0) {
            state.contestStartTime = arenaState.contestLocalStartTime;
        } else {
            state.contestStartTime = null; // Ensure it's null if not properly provided
        }
  */      
		console.log(`state: ${JSON.stringify(state)}`);
    } catch (error) {
        console.log("Failed to load ArenaState:", error);
    }

    try {
        const problemState = await callApi('GET', `contestant/contests/${contestId}/users/${userId}/problemState`);
        state.problemState = problemState;
		console.log(`state: ${JSON.stringify(state)}`);
    } catch (error) {
        console.log("Failed to load ProblemState:", error);
    }

    try {
        const permanentState = await callApi('GET', `contestant/contests/${contestId}/users/${userId}/permanentState`);
        state.permanentState = permanentState;
		console.log(`state: ${JSON.stringify(state)}`);
    } catch (error) {
        console.log("Failed to load PermanentState:", error);
    }

    try {
        const problemMetadata = await callApi('GET', `contestant/problem/metadata/${contestId}`);
        state.problemMetadata = problemMetadata; 
		console.log(`state: ${JSON.stringify(state)}`);
    } catch (error) {
        console.log("Failed to load ProblemMetadata:", error);
    }

	try {
	    await fetchProjectStructure(contestId);
		console.log(`state: ${JSON.stringify(state)}`);
	} catch (error) {
	    console.log("Failed to fetch project structure:", error);
	}

	console.log(`final state from module: ${JSON.stringify(state)}`);

};


export async function fetchCurrentContest(currentContestNameElement, currentContestStartTimeElement, registerContestIdInput) {
    try {
        const contestData = await callApi('GET', 'contestant/contests/current');
        console.log('Fetched current contest:', contestData);
        if (contestData) {
            currentContestNameElement.textContent = contestData.contestName;
            const startTime = new Date(contestData.startTime);
            currentContestStartTimeElement.textContent = `Starts: ${startTime.toLocaleDateString()} at ${startTime.toLocaleTimeString()}`;
            registerContestIdInput.value = contestData.contestName;
        } else {
            currentContestNameElement.textContent = 'No contest found.';
            currentContestStartTimeElement.textContent = '';
        }
    } catch (error) {
        console.error("Failed to fetch current contest:", error);
        currentContestNameElement.textContent = 'Error loading contest.';
        currentContestStartTimeElement.textContent = '';
    }
}

