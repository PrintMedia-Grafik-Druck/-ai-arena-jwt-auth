// state-manager.js

/**
 * Global state object for the application.
 * This is the single source of truth for UI and data states.
 */
/*export const state = {
    isSidebarOpen: true,
    theme: 'dark',
    currentPage: 'register', // 'dashboard', 'admin', 'register' - Start on register page
    geminiOutput: {},
    activeTab: null,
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
    contestStartTime: null,
    isContestActive: false,
    countdownIntervalId: null,
    serverArenaStateFetchedAt: null,
    serverAsOfMillisSinceStart: null,
    serverAsOfMillisSincePrompt: null,

    // NEW: Properties for score and bonus tracking
    score: 0,
    scoreLog: []
};
*/
import { state } from './state.js';
/**
 * Calculates the current bonus timer value for the prompt.
 * It subtracts the elapsed time since the last server update from the bonus countdown value.
 *
 * @returns {number} The remaining time in milliseconds, or 0 if no valid countdown exists.
 */
export function getPromptBonusTimerValue() {
    if (!state.serverArenaStateFetchedAt || state.timeBonusCountdown <= 0) {
        return 0;
    }
    const elapsedSinceServerFetch = Date.now() - state.serverArenaStateFetchedAt;
    const remainingTime = state.arenaState.cMaxPromptSpeed - (state.serverAsOfMillisSincePrompt + elapsedSinceServerFetch)/1000;
    return Math.max(0, remainingTime);
}

/**
 * Calculates the current bonus timer value for the entire problem.
 * It subtracts the elapsed time since the last server update from the bonus countdown value.
 *
 * @returns {number} The remaining time in milliseconds, or 0 if no valid countdown exists.
 */
export function getProblemBonusTimerValue() {
    if (!state.serverArenaStateFetchedAt || state.timeBonusCountdown <= 0) {
        return 0;
    }
    const elapsedSinceServerFetch = Date.now() - state.serverArenaStateFetchedAt;
	const remainingTime = state.arenaState.cMaxProblemSpeed - (state.serverAsOfMillisSinceStart + elapsedSinceServerFetch)/1000;
    return Math.max(0, remainingTime);
}

/**
 * Updates the state object by merging a new partial state object.
 * This is the single, controlled way to update the global state.
 *
 * @param {object} partialState - An object containing key-value pairs to merge into the state.
 */
export function updateState(partialState) {
    Object.assign(state, partialState);
    console.log('State updated:', partialState);
}

/**
 * Takes a number of points and a description, then updates the score in the state.
 * A log of the bonus is also added to the scoreLog array.
 *
 * @param {number} points - The number of points to add to the score.
 * @param {string} description - A description of the bonus event.
 */
export function updateScoreWithBonus(points, description) {
    if (typeof points === 'number' && typeof description === 'string') {
        state.score += points;
        state.scoreLog.push({
            points,
            description,
            timestamp: Date.now()
        });
        console.log(`Score updated. Added ${points} for: ${description}. New score: ${state.score}`);
    } else {
        console.warn('Invalid input provided to updateScoreWithBonus. Requires a number and a string.');
    }
}
