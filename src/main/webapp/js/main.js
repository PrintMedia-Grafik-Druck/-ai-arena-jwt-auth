document.addEventListener('DOMContentLoaded', () => {
    // ------------------------- DOM Element Selectors -------------------------
    const geminiPromptInput = document.getElementById('geminiPrompt');
    const geminiResponseOutput = document.getElementById('geminiResponse');
    const viewProjectBtn = document.getElementById('viewProjectBtn');
    const submitCodeBtn = document.getElementById('submitCodeBtn');
    const sendPromptBtn = document.getElementById('sendPromptBtn');
    const projectViewContainer = document.getElementById('projectView');
    const projectFilesContainer = document.getElementById('projectFiles');
    const fileContentContainer = document.getElementById('fileContent');
    const scoreDisplay = document.getElementById('scoreDiv');
    const buildOutputDisplay = document.getElementById('buildOutput');
    const instructionsDisplay = document.getElementById('instructions');

    // ------------------------- API Configuration -------------------------
    /**
     * Dynamically determine the API base path from the current page location.
     * This allows the application to work under any deployment context path.
     * Removes the filename from the pathname to get the directory, then appends 'api'.
     */
    function getApiBasePath() {
        const pathname = window.location.pathname;
        const lastSlashIndex = pathname.lastIndexOf('/');
        const contextPath = lastSlashIndex > 0 ? pathname.substring(0, lastSlashIndex) : '';
        return `${contextPath}/api`;
    }

    const API_BASE = getApiBasePath();

    // ------------------------- State Variables -------------------------
    let promptCount = 0;
    const startTime = new Date();
    let contestId = null;
    let userId = 'user123'; // Default user ID
    let lastAIReply = null; // Store the last AI reply for testing

    // ------------------------- Helper Functions -------------------------

    async function fetchData(url, method = 'GET', body = null, contentType = null) {
        const headers = {};
        if (contentType) {
            headers['Content-Type'] = contentType;
        }
        const options = {
            method,
            headers,
        };

        if (body !== null) {
            options.body = body;
        }

        const response = await fetch(url, options);
        if (!response.ok) {
            const message = await response.text();
            throw new Error(`HTTP error! status: ${response.status}, message: ${message}`);
        }
        return response;
    }

    async function initializeContest() {
        try {
            const response = await fetchData(`${API_BASE}/contestant/contests/current`);
            const currentContest = await response.json();
            contestId = currentContest.contestId;
            console.log('Current contest:', contestId);

            // Load problem metadata to show instructions
            await loadProblemMetadata();
        } catch (error) {
            console.error('Error loading current contest:', error);
            instructionsDisplay.value = 'Error: No active contest found. Please create a contest using the admin interface.';
        }
    }

    async function loadProblemMetadata() {
        if (!contestId) {
            instructionsDisplay.value = 'No active contest.';
            return;
        }
        try {
            const response = await fetchData(`${API_BASE}/contestant/problem/metadata/${contestId}`);
            const metadata = await response.json();
            instructionsDisplay.value = metadata.description || 'No instructions available.';
        } catch (error) {
            console.error('Error loading problem metadata:', error);
            instructionsDisplay.value = 'Error loading instructions.';
        }
    }

    function displayError(container, message) {
        console.error(message);
        container.textContent = `Error: ${message}`;
    }

    function clearContent(element) {
        element.innerHTML = '';
        if (element.value !== undefined) {
            element.value = '';
        }
    }

    // ------------------------- Project Structure Functions -------------------------

    async function fetchProjectStructure() {
        if (!contestId) {
            displayError(projectFilesContainer, 'No active contest. Cannot load project structure.');
            return;
        }

        clearContent(projectFilesContainer);
        projectFilesContainer.textContent = 'Loading project structure...';
        clearContent(fileContentContainer);

        try {
            const response = await fetchData(`${API_BASE}/admin/contests/${contestId}/srcContents`);
            const data = await response.json();
            console.log('Project structure:', data);
            renderProjectStructure(data, projectFilesContainer);
        } catch (error) {
            displayError(projectFilesContainer, `Error fetching project structure: ${error.message}`);
        }
    }

    function renderProjectStructure(filesObject, container) {
        clearContent(container);
        if (!filesObject || Object.keys(filesObject).length === 0) {
            container.textContent = "Project is empty or structure could not be loaded.";
            return;
        }

        const ul = document.createElement('ul');
        const filePaths = Object.keys(filesObject).sort();

        filePaths.forEach(filePath => {
            const li = document.createElement('li');
            li.textContent = filePath;
            li.classList.add('file');
            li.addEventListener('click', () => loadFileContent(filePath));
            ul.appendChild(li);
        });

        container.appendChild(ul);
    }

    async function loadFileContent(filePath) {
        if (!contestId) {
            displayError(fileContentContainer, 'No active contest.');
            return;
        }

        clearContent(fileContentContainer);
        fileContentContainer.textContent = 'Loading file content...';
        try {
            const response = await fetchData(
                `${API_BASE}/admin/contests/${contestId}/srcFile`,
                'POST',
                filePath,
                'text/plain'
            );
            const content = await response.text();
            fileContentContainer.textContent = content;
        } catch (error) {
            displayError(fileContentContainer, `Error fetching file content: ${error.message}`);
        }
    }

    // ------------------------- Gemini Prompt Handling -------------------------

    sendPromptBtn.addEventListener('click', async () => {
        if (!contestId) {
            alert('No active contest. Please wait for contest to load or create one.');
            return;
        }

        const geminiPrompt = geminiPromptInput.value.trim();
        if (!geminiPrompt) {
            alert('Please enter a prompt for Gemini.');
            return;
        }

        promptCount++;
        clearContent(geminiResponseOutput);
        geminiResponseOutput.value = 'Loading response...';

        try {
            const response = await fetchData(
                `${API_BASE}/contestant/contests/${contestId}/users/${userId}/prompt`,
                'POST',
                geminiPrompt,
                'text/plain'
            );
            const promptResponse = await response.json();

            // Store the AI reply for testing
            lastAIReply = promptResponse.reply;

            // Display the reply text
            geminiResponseOutput.value = promptResponse.reply.text || 'No response text';

            // Display artifacts info if available
            if (promptResponse.reply.artifacts && Object.keys(promptResponse.reply.artifacts).length > 0) {
                geminiResponseOutput.value += '\n\n--- Generated Files ---\n';
                for (const [fileName, content] of Object.entries(promptResponse.reply.artifacts)) {
                    geminiResponseOutput.value += `\n${fileName}:\n${content}\n`;
                }
            }

            // Update score display
            if (promptResponse.arenaState) {
                scoreDisplay.textContent = `Score: ${promptResponse.arenaState.score} | Prompts Used: ${promptResponse.arenaState.promptsUsed}`;
            }
        } catch (error) {
            displayError(geminiResponseOutput, `Error generating code: ${error.message}`);
        }
    });

    // ------------------------- Project View Handling -------------------------

    viewProjectBtn.addEventListener('click', () => {
        projectViewContainer.style.display = 'block';
        fetchProjectStructure();
    });

    // ------------------------- Code Submission Handling -------------------------

    submitCodeBtn.addEventListener('click', async () => {
        if (!contestId) {
            alert('No active contest.');
            return;
        }

        if (!lastAIReply) {
            alert('Please generate code with Gemini first.');
            return;
        }

        clearContent(buildOutputDisplay);
        buildOutputDisplay.value = 'Running tests...';

        try {
            const response = await fetchData(
                `${API_BASE}/contestant/contests/${contestId}/users/${userId}/test`,
                'POST',
                JSON.stringify(lastAIReply),
                'application/json'
            );
            const testResponse = await response.json();

            // Display build output
            if (testResponse.output && testResponse.output.output) {
                buildOutputDisplay.value = testResponse.output.output.join('\n');
            }

            // Display test results
            const testsPassed = testResponse.output?.testsPassed || 0;
            const testsFailed = testResponse.output?.testsFailed || 0;
            const buildSuccessful = testsFailed === 0 && testsPassed > 0;

            scoreDisplay.textContent = buildSuccessful
                ? `Build Successful! Tests Passed: ${testsPassed} | Score: ${testResponse.arenaState?.score || 0}`
                : `Build Failed. Tests Passed: ${testsPassed}, Failed: ${testsFailed}`;

            // Show bonuses if any
            if (testResponse.bonuses && testResponse.bonuses.length > 0) {
                scoreDisplay.textContent += '\nBonuses: ';
                testResponse.bonuses.forEach(bonus => {
                    scoreDisplay.textContent += `${bonus.bonusName} (+${bonus.bonusPoints}) `;
                });
            }
        } catch (error) {
            displayError(buildOutputDisplay, `Error submitting and testing: ${error.message}`);
            scoreDisplay.textContent = 'Build Failed.';
        }
    });

    // ------------------------- Initial Setup -------------------------

    // Initialize contest on load
    initializeContest();
});