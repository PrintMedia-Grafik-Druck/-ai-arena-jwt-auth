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

    // ------------------------- API Endpoints -------------------------
    const API_PROJECT_URL = '/vibe-coder-poc/api/project';
    const API_GENERATE_URL = '/vibe-coder-poc/api/generate';
    const API_PROJECT_FILE_URL = '/vibe-coder-poc/api/project/file';
    const API_PROJECT_SUBMIT_URL = '/vibe-coder-poc/api/project/submit';
    const API_INSTRUCTIONS_URL = '/vibe-coder-poc/api/instructions';

    // ------------------------- State Variables -------------------------
    let promptCount = 0;
    const startTime = new Date();

    // ------------------------- Helper Functions -------------------------

    async function fetchData(url, method = 'GET', body = null, contentType = null) {
        const headers = {};
        if (contentType) {
            headers['Content-Type'] = contentType;
        }
        const options = {
            method,
            headers,
            body,
        };

        const response = await fetch(url, options);
        if (!response.ok) {
            const message = await response.text();
            throw new Error(`HTTP error! status: ${response.status}, message: ${message}`);
        }
        return response;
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
        clearContent(projectFilesContainer);
        projectFilesContainer.textContent = 'Loading project structure...';
        clearContent(fileContentContainer);
        try {
            const response = await fetchData(API_PROJECT_URL);
            const data = await response.json();
            console.log('Project structure:', data);
            renderProjectTree(data, projectFilesContainer);
        } catch (error) {
            displayError(projectFilesContainer, `Error fetching project structure: ${error.message}`);
        }
    }

	function renderProjectTree(data, container) {
	    clearContent(container);
	    if (!data || data.length === 0) {
	        container.textContent = "Project is empty or structure could not be loaded.";
	        console.log("No data or empty data for project tree."); // DEBUG
	        return;
	    }

	    console.log("--- Starting renderProjectTree ---"); // DEBUG
	    console.log("Raw data received:", data); // DEBUG

	    // 1. Create a map for quick lookup of all items by their path
	    const itemMap = new Map();
	    data.forEach(item => {
	        itemMap.set(item.path, {
	            name: item.name,
	            path: item.path,
	            directory: item.directory,
	            children: item.directory ? [] : null // Initialize children array for directories
	        });
	    });
	    console.log("itemMap populated:", Array.from(itemMap.keys())); // DEBUG

	    // 2. Define the project root name (must match your Java constant)
	    const PROJECT_ROOT_NAME = "lambda-warmer-project";

	    // **IMPORTANT POTENTIAL FIX:**
	    // 3. Create a virtual root node to hold top-level items
	    //    Its path needs to be empty string for items like "pom.xml" and "src" to match as children.
	    const virtualRootNode = {
	        name: PROJECT_ROOT_NAME,
	        path: '', // <<<<<<< --- KEY CHANGE HERE --- >>>>>>>
	        directory: true,
	        children: []
	    };
	    console.log("Initial virtualRootNode:", virtualRootNode); // DEBUG

	    // 4. Link children to their parents
	    itemMap.forEach(item => {
	        console.log(`Processing item for linking: ${item.name} (Path: ${item.path})`); // DEBUG
	        const parts = item.path.split('/');

	        let parentPath;
	        if (parts.length === 1) { // This is a top-level item like "pom.xml" or "src"
	            parentPath = ''; // Its parent is the virtual root, which has an empty path
	        } else {
	            parentPath = parts.slice(0, -1).join('/'); // Get the path of the actual parent directory
	        }
	        console.log(`  Calculated parentPath: '${parentPath}'`); // DEBUG

	        let parentNode;
	        if (parentPath === '') {
	            parentNode = virtualRootNode;
	        } else {
	            parentNode = itemMap.get(parentPath);
	        }

	        if (parentNode && parentNode.children) {
	            parentNode.children.push(item);
	            console.log(`  Successfully added '${item.name}' to parent '${parentNode.name}'. Parent now has ${parentNode.children.length} children.`); // DEBUG
	        } else if (parentNode) {
	            console.warn(`  Parent node '${parentPath}' found for '${item.path}' but it's not a directory (or children is null).`); // DEBUG
	        } else {
	            console.warn(`  Parent node '${parentPath}' not found in itemMap for '${item.path}'.`); // DEBUG
	        }
	    });

	    console.log("Final virtualRootNode after linking:", virtualRootNode); // DEBUG
	    console.log("Children of virtualRootNode:", virtualRootNode.children); // DEBUG

	    // 5. Recursive function to render the tree starting from a given node
	    function renderNode(currentNode, parentUlElement) {
	        console.log(`renderNode called for: '${currentNode.name}' (Path: '${currentNode.path}')`); // DEBUG
	        console.log(`  Children to process:`, currentNode.children); // DEBUG

	        if (!currentNode.children || currentNode.children.length === 0) {
	            console.log(`  No children or not a directory for '${currentNode.name}'. Returning.`); // DEBUG
	            return;
	        }

	        // Sort children: directories first, then alphabetically
	        const sortedChildren = currentNode.children.sort((a, b) => {
	            if (a.directory && !b.directory) return -1;
	            if (!a.directory && b.directory) return 1;
	            return a.name.localeCompare(b.name);
	        });

	        sortedChildren.forEach(item => {
	            console.log(`  Rendering item: '${item.name}' (Path: '${item.path}')`); // DEBUG
	            const li = document.createElement('li');
	            li.textContent = item.name;
	            li.dataset.path = item.path;

	            if (item.directory) {
	                li.classList.add('directory');
	                const childUl = document.createElement('ul');
	                renderNode(item, childUl); // Recurse
	                li.appendChild(childUl);
	            } else { // It's a file
	                li.classList.add('file');
	                li.addEventListener('click', () => loadFileContent(item.path));
	            }
	            parentUlElement.appendChild(li);
	        });
	        console.log(`Finished rendering children for: '${currentNode.name}'`); // DEBUG
	    }

	    // 6. Start rendering by passing the 'virtualRootNode' and the initial 'container' ul
	    const rootUl = document.createElement('ul');
	    container.appendChild(rootUl);
	    console.log("Calling renderNode with virtualRootNode and rootUl..."); // DEBUG
	    renderNode(virtualRootNode, rootUl);
	    console.log("--- Finished renderProjectTree ---"); // DEBUG
	}
	
	
    async function loadFileContent(filePath) {
        clearContent(fileContentContainer);
        fileContentContainer.textContent = 'Loading file content...';
        try {
            const response = await fetchData(`${API_PROJECT_FILE_URL}?path=${encodeURIComponent(filePath)}`);
            const content = await response.text();
            fileContentContainer.textContent = content;
        } catch (error) {
            displayError(fileContentContainer, `Error fetching file content: ${error.message}`);
        }
    }

    // ------------------------- Gemini Prompt Handling -------------------------

    sendPromptBtn.addEventListener('click', async () => {
        const geminiPrompt = geminiPromptInput.value.trim();
        if (!geminiPrompt) {
            alert('Please enter a prompt for Gemini.');
            return;
        }
        promptCount++;
        clearContent(geminiResponseOutput); // Clear previous response
        geminiResponseOutput.value = 'Loading response...'; // Indicate loading

        try {
            const response = await fetchData(API_GENERATE_URL, 'POST', geminiPrompt, 'text/plain');
            const generatedCode = await response.text();
            geminiResponseOutput.value = generatedCode;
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
        const generatedCode = geminiResponseOutput.value.trim();
        if (!generatedCode) {
            alert('Please wait for Gemini to generate code.');
            return;
        }

        const cleanedCode = generatedCode.split('\n').filter(line => !line.trim().startsWith('```')).join('\n');
        console.log('Cleaned code:', cleanedCode);
		clearContent(buildOutputDisplay); // Clear previous response
		buildOutputDisplay.value = 'Loading response...'; // Indicate loading

        try {
            const response = await fetchData(API_PROJECT_SUBMIT_URL, 'POST', cleanedCode, 'text/plain');
            const buildResult = await response.json();
            buildOutputDisplay.value = buildResult.buildOutput;
            scoreDisplay.textContent = buildResult.buildSuccessful ? 'Build Successful.' : 'Build Failed.';
        } catch (error) {
            displayError(buildOutputDisplay, `Error submitting and building: ${error.message}`);
            scoreDisplay.textContent = 'Build Failed.';
        }
    });

    // ------------------------- Initial Setup -------------------------

    fetchData(API_INSTRUCTIONS_URL)
        .then(response => response.text())
        .then(data => instructionsDisplay.value = data)
        .catch(error => displayError(instructionsDisplay.parentElement, `Error fetching instructions: ${error.message}`));
});