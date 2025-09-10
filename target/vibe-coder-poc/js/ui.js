/**
         * A helper function to get the correct Lucide icon for a given file name.
         */
        const getFileIcon = (filename) => {
            const extension = filename.split('.').pop();
            switch (extension) {
                case 'js':
                case 'jsx':
                case 'ts':
                case 'tsx':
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
		 * Recursively generates HTML for a file tree from a nested object.
		 * The parentPath parameter is necessary to build the full file path.
		 */
		export const generateFileTreeHtml = (structure, parentPath = '') => {
		    if (!structure) {
		        return '';
		    }
		    let html = '<ul class="space-y-2">';
		    for (const name in structure) {
		        if (structure.hasOwnProperty(name)) {
		            const item = structure[name];
		            const isFolder = typeof item === 'object' && !item.content;
		            const icon = isFolder ? 'folder' : getFileIcon(name);
		            const iconColor = isFolder ? 'text-blue-400' : (icon === 'file-code' ? 'text-yellow-400' : 'text-gray-400');
		            const filePath = parentPath ? `${parentPath}/${name}` : name;

		            if (!isFolder) {
		                html += `
		                    <li class="flex items-center gap-2 cursor-pointer hover:text-white transition-colors duration-200" data-filepath="${filePath}">
		                        <i data-lucide="${icon}" class="w-4 h-4 ${iconColor}"></i>
		                        <span>${name}</span>
		                    </li>
		                `;
		            } else {
		                html += `
		                    <li class="flex items-center gap-2 text-gray-400">
		                        <i data-lucide="${icon}" class="w-4 h-4 ${iconColor}"></i>
		                        <span>${name}</span>
		                    </li>
		                `;
		                html += `<ul class="ml-4 space-y-2">${generateFileTreeHtml(item, filePath)}</ul>`;
		            }
		        }
		    }
		    html += '</ul>';
		    return html;
		};

