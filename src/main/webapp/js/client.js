import { showAlert } from './globals.js';

/**
 * Automatically deduce the API base URL from the current page location.
 * Extracts: protocol, host (hostname:port), and context path from pathname.
 * Handles multi-level paths correctly by removing the filename and keeping the directory structure.
 *
 * Examples:
 *   http://localhost:8080/vibe-coder-poc/arena.html -> http://localhost:8080/vibe-coder-poc/api/
 *   http://localhost:8080/a/b/c/index.html -> http://localhost:8080/a/b/c/api/
 *   http://localhost:8080/app/pages/admin/dashboard.html -> http://localhost:8080/app/pages/admin/api/
 */
function getApiBaseUrl() {
    const { protocol, host, pathname } = window.location;
    // Extract the directory path by removing the filename (everything after the last '/')
    const lastSlashIndex = pathname.lastIndexOf('/');
    const contextPath = lastSlashIndex > 0 ? pathname.substring(0, lastSlashIndex) : '';
    return `${protocol}//${host}${contextPath}/api/`;
}

const API_BASE_URL = getApiBaseUrl();

/**
 * Generic function to make API calls.
 * @param {string} method HTTP method (GET, POST).
 * @param {string} path API endpoint path.
 * @param {any} [body=null] Request body for POST. Will be stringified if object, or sent as plain text.
 * @returns {Promise<Object>} JSON response from the API.
 */
export async function callApi(method, path, body = null) {
    const headers = {
        'Accept': 'application/json, text/plain, */*' 
    };

    const config = {
        method: method,
        headers: headers
    };

    if (body !== null) {
        if (typeof body === 'string') {
            config.headers['Content-Type'] = 'text/plain';
            config.body = body;
        } else {
            config.headers['Content-Type'] = 'application/json';
            config.body = JSON.stringify(body);
        }
    }

    try {
        const response = await fetch(`${API_BASE_URL}${path}`, config);

        if (!response.ok) {
            const errorText = await response.text();
            showAlert(`Error ${response.status}: ${errorText || response.statusText}`);
            throw new Error(`HTTP error! status: ${response.status}, message: ${errorText}`);
        }

        const contentType = response.headers.get("content-type");
        
        if (path.includes("/new") || path.includes("/register")) { 
            return await response.text();
        } 
        else if (contentType && contentType.includes("application/json")) {
            try {
                return await response.json(); 
            } catch (jsonParseError) {
                console.warn(`JSON parse failed for path: ${path}. Server responded with: '${await response.text()}'`);
                return await response.text(); 
            }
        } 
        else {
            return await response.text();
        }
    } catch (error) {
        console.error(`API call ${method} ${path} failed:`, error);
        if (!error.message.includes("HTTP error")) { 
            showAlert(`API call failed: ${error.message}`);
        }
        throw error;
    }
}


