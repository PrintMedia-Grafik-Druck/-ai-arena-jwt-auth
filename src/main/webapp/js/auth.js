let authToken = null;
let memberInfo = null;
let isLoading = false;
let refreshTimeout = null;

function initAuth() {
    const urlParams = new URLSearchParams(window.location.search);
    const token = urlParams.get('token');
    if (token) {
        authToken = token;
        memberInfo = getMemberInfo(token);
        if (memberInfo?.exp) scheduleTokenRefresh(memberInfo.exp);
        window.history.replaceState({}, document.title, window.location.pathname);
    }
    updateAuthUI();
}

function getAuthToken() {
    return authToken;
}

function getMemberInfo(token) {
    try {
        const parts = token.split('.');
        if (parts.length !== 3) return null;
        const payload = parts[1];
        const decoded = atob(payload.replace(/-/g, '+').replace(/_/g, '/'));
        const data = JSON.parse(decoded);
        return {
            handle: data.handle || data.sub || 'Unknown',
            exp: data.exp ? data.exp * 1000 : null
        };
    } catch (e) {
        console.error('Token decoding failed:', e);
        return null;
    }
}

function scheduleTokenRefresh(expirationTime) {
    if (refreshTimeout) clearTimeout(refreshTimeout);
    const now = Date.now();
    const expiresIn = expirationTime - now;
    const refreshThreshold = 5 * 60 * 1000;

    if (expiresIn > refreshThreshold) {
        refreshTimeout = setTimeout(() => refreshToken(), expiresIn - refreshThreshold);
    } else if (expiresIn > 0) {
        refreshToken();
    } else {
        logout();
    }
}

function refreshToken() {
    if (!authToken) return;
    showLoading(true);
    fetch('/api/auth/refresh', {
        method: 'POST',
        headers: { 'Authorization': `Bearer ${authToken}` }
    })
    .then(response => {
        if (!response.ok) throw new Error(`HTTP ${response.status}`);
        return response.json();
    })
    .then(data => {
        if (!data.token) throw new Error('Invalid token response');
        authToken = data.token;
        memberInfo = getMemberInfo(data.token);
        if (memberInfo?.exp) scheduleTokenRefresh(memberInfo.exp);
        updateAuthUI();
    })
    .catch(error => {
        console.error('Token refresh failed:', error);
        logout();
    })
    .finally(() => showLoading(false));
}

function login() {
    const returnUrl = encodeURIComponent(window.location.href);
    window.location.href = `https://accounts.topcoder.com/member?retUrl=${returnUrl}`;
}

function logout() {
    authToken = null;
    memberInfo = null;
    if (refreshTimeout) clearTimeout(refreshTimeout);
    const returnUrl = encodeURIComponent(window.location.origin);
    window.location.href = `https://accounts.topcoder.com/member/logout?retUrl=${returnUrl}`;
}

function showLoading(loading) {
    isLoading = loading;
    updateAuthUI();
}

function updateAuthUI() {
    let container = document.getElementById('auth-container');
    if (!container) {
        const headerRight = document.querySelector('.header-right');
        if (!headerRight) return;
        container = document.createElement('div');
        container.id = 'auth-container';
        container.style.display = 'flex';
        container.style.alignItems = 'center';
        container.style.gap = '10px';
        headerRight.appendChild(container);
    }

    if (isLoading) {
        container.innerHTML = `<div class="spinner" style="width:24px;height:24px;border:2px solid rgba(255,255,255,0.3);border-top-color:#fff;border-radius:50%;animation:spin 1s linear infinite;"></div>`;
    } else if (authToken && memberInfo) {
        container.innerHTML = `
            <span class="header-title" style="margin-right:10px;font-size:14px;">${memberInfo.handle}</span>
            <button class="btn-icon" id="logoutBtn" title="Logout">
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                    <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4" stroke="currentColor" stroke-width="2"/>
                    <polyline points="16 17 21 12 16 7" stroke="currentColor" stroke-width="2"/>
                    <line x1="21" y1="12" x2="9" y2="12" stroke="currentColor" stroke-width="2"/>
                </svg>
            </button>
        `;
        const logoutBtn = container.querySelector('#logoutBtn');
        if (logoutBtn) logoutBtn.addEventListener('click', logout);
    } else {
        container.innerHTML = `
            <button class="btn-icon" id="loginBtn" title="Login">
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                    <path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2" stroke="currentColor" stroke-width="2"/>
                    <circle cx="12" cy="7" r="4" stroke="currentColor" stroke-width="2"/>
                </svg>
            </button>
        `;
        const loginBtn = container.querySelector('#loginBtn');
        if (loginBtn) loginBtn.addEventListener('click', login);
    }
}

if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', initAuth);
} else {
    initAuth();
}

// Export for modules
if (typeof module !== 'undefined' && module.exports) {
    module.exports = { getAuthToken, getMemberInfo, login, logout, updateAuthUI };
}
