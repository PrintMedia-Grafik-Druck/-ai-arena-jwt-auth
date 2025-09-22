/**
 * A helper function to get the correct Lucide icon for a given file name.
 */
const getFileIcon = (filename) => {
    // Trim the filename before processing
    const trimmedFilename = filename.trim();
    const extension = trimmedFilename.split('.').pop();
    switch (extension) {
        case 'js':
        case 'jsx':
        case 'ts':
        case 'tsx':
		case 'xml':
            return 'file-code';
        case 'css':
        case 'scss':
        case 'less':
            return 'file-css';
        case 'html':
        case 'htm':
            return 'file-html';
        case 'json':
            return 'file-json';
        case 'md':
		case 'lst':
            return 'file-text';
        case 'java':
        case 'py':
        case 'cpp':
        case 'c':
            return 'file-code';
        default:
            return 'file';
    }
};


/**
 * This function builds and renders the file tree as HTML.
 * The function's behavior changes based on the type of the 'paths' argument.
 *
 * @param {string[]|object} paths - A flat array of fully qualified file paths on the initial call,
 * or a nested object representing the file tree on recursive calls.
 * @param {string} parentPath - The path of the current parent directory.
 * @returns {string} The HTML string for the file tree.
 */
export const generateFileTreeHtml = (paths, parentPath = '') => {
    // First, handle the base case: a flat array of paths.
    if (Array.isArray(paths)) {
        const tree = {};
        paths.forEach(path => {
            // Normalize path separators and trim the whole path
            const normalizedPath = path.replace(/\\/g, '/').trim();
            if (!normalizedPath) return; // Skip empty paths

            const parts = normalizedPath.split('/');
            let currentLevel = tree;
            parts.forEach((part, index) => {
                const trimmedPart = part.trim();
                if (index === parts.length - 1) {
                    currentLevel[trimmedPart] = true;
                } else {
                    if (!currentLevel[trimmedPart]) {
                        currentLevel[trimmedPart] = {};
                    }
                    currentLevel = currentLevel[trimmedPart];
                }
            });
        });
        // Call the function recursively with the newly created tree object.
        return generateFileTreeHtml(tree, parentPath);
    }

    // Now, handle the recursive case: a nested object.
    let html = '<ul class="space-y-2">';
    for (const name in paths) {
        const item = paths[name];
		let isFolder;
		if (Object.keys(item).length > 0) {
		    isFolder = true;
			// This is a branch (a folder) because it has keys.
		    // You would continue building the tree here.
		} else {
			isFolder = false;
		    // This is a leaf (a file) because it has no keys.
		    // You would render the final file item here.
		}
//		const isFolder = typeof item === 'object' && item !== null;
		console.log(`Found item ${name} and is folder == ${isFolder}`);
        const icon = isFolder ? 'folder' : getFileIcon(name);
        const iconColor = isFolder ? 'text-blue-400' : (icon === 'file-code' ? 'text-yellow-400' : 'text-gray-400');
        const filePath = parentPath ? `${parentPath}/${name}` : name;

        if (isFolder) {
            html += `
                <li class="flex items-center gap-2 text-gray-400">
                    <i data-lucide="${icon}" class="w-4 h-4 ${iconColor}"></i>
                    <span>${name}</span>
                </li>
            `;
            // The recursive call is made with the nested object for the next level
            html += `<ul class="ml-4 space-y-2">${generateFileTreeHtml(item, filePath)}</ul>`;
        } else {
            html += `
                <li class="flex items-center gap-2 cursor-pointer hover:text-white transition-colors duration-200" data-filepath="${filePath}">
                    <i data-lucide="${icon}" class="w-4 h-4 ${iconColor}"></i>
                    <span>${name}</span>
                </li>
            `;
        }
    }
    html += '</ul>';
    return html;
};
