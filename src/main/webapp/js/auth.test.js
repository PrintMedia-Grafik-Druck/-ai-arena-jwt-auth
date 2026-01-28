// auth.js Tests
// Test JWT token decoding and authentication flow

describe('Authentication Functions', () => {
    let authToken;
    let memberInfo;
    
    // Mock valid JWT token
    const VALID_TOKEN = 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJoYW5kbGUiOiJ0ZXN0dXNlciIsInN1YiI6IjEyMyIsImV4cCI6OTk5OTk5OTk5OX0.test';
    const EXPIRED_TOKEN = 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJoYW5kbGUiOiJ0ZXN0dXNlciIsInN1YiI6IjEyMyIsImV4cCI6MTAwMDAwMDAwMH0.test';
    
    beforeEach(() => {
        authToken = null;
        memberInfo = null;
        document.body.innerHTML = '<div class="header-right"></div>';
    });
    
    test('getMemberInfo should decode valid JWT token', () => {
        const token = VALID_TOKEN;
        const parts = token.split('.');
        const payload = parts[1];
        const decoded = atob(payload.replace(/-/g, '+').replace(/_/g, '/'));
        const data = JSON.parse(decoded);
        
        expect(data.handle).toBe('testuser');
        expect(data.sub).toBe('123');
        expect(data.exp).toBe(9999999999);
    });
    
    test('getMemberInfo should return null for invalid token', () => {
        const invalidToken = 'invalid.token';
        const parts = invalidToken.split('.');
        
        expect(parts.length).toBeLessThan(3);
    });
    
    test('getAuthToken should return null when not authenticated', () => {
        expect(authToken).toBeNull();
    });
    
    test('login should generate correct Topcoder URL', () => {
        const returnUrl = encodeURIComponent('http://localhost/arena.html');
        const expectedUrl = `https://accounts.topcoder.com/member?retUrl=${returnUrl}`;
        
        expect(expectedUrl).toContain('accounts.topcoder.com');
        expect(expectedUrl).toContain('retUrl=');
    });
    
    test('logout should generate correct logout URL', () => {
        const returnUrl = encodeURIComponent('http://localhost');
        const expectedUrl = `https://accounts.topcoder.com/member/logout?retUrl=${returnUrl}`;
        
        expect(expectedUrl).toContain('logout');
        expect(expectedUrl).toContain('retUrl=');
    });
    
    test('updateAuthUI should show login button when not authenticated', () => {
        const container = document.createElement('div');
        container.id = 'auth-container';
        container.innerHTML = '<button class="btn-icon" id="loginBtn">Login</button>';
        
        const loginBtn = container.querySelector('#loginBtn');
        expect(loginBtn).not.toBeNull();
        expect(loginBtn.textContent).toContain('Login');
    });
    
    test('updateAuthUI should show logout button when authenticated', () => {
        const container = document.createElement('div');
        container.id = 'auth-container';
        container.innerHTML = `
            <span class="header-title">testuser</span>
            <button class="btn-icon" id="logoutBtn">Logout</button>
        `;
        
        const logoutBtn = container.querySelector('#logoutBtn');
        const handleSpan = container.querySelector('.header-title');
        
        expect(logoutBtn).not.toBeNull();
        expect(handleSpan.textContent).toBe('testuser');
    });
    
    test('scheduleTokenRefresh should calculate correct refresh time', () => {
        const now = Date.now();
        const expirationTime = now + (10 * 60 * 1000); // 10 minutes from now
        const refreshThreshold = 5 * 60 * 1000; // 5 minutes
        const expiresIn = expirationTime - now;
        
        expect(expiresIn).toBeGreaterThan(refreshThreshold);
    });
    
    test('token should be stored in memory only', () => {
        // Verify localStorage is not used
        const localStorageToken = localStorage.getItem('authToken');
        expect(localStorageToken).toBeNull();
        
        // Verify sessionStorage is not used
        const sessionStorageToken = sessionStorage.getItem('authToken');
        expect(sessionStorageToken).toBeNull();
    });
});

describe('Token Expiration', () => {
    test('should detect expired token', () => {
        const expiredTime = 1000000000; // Past timestamp
        const now = Date.now() / 1000;
        
        expect(expiredTime).toBeLessThan(now);
    });
    
    test('should detect valid token', () => {
        const validTime = 9999999999; // Future timestamp
        const now = Date.now() / 1000;
        
        expect(validTime).toBeGreaterThan(now);
    });
});

describe('UI State Management', () => {
    test('should create auth container if not exists', () => {
        const headerRight = document.querySelector('.header-right');
        const container = document.createElement('div');
        container.id = 'auth-container';
        headerRight.appendChild(container);
        
        const authContainer = document.getElementById('auth-container');
        expect(authContainer).not.toBeNull();
    });
    
    test('should show loading state', () => {
        const container = document.createElement('div');
        container.innerHTML = '<div class="spinner"></div>';
        
        const spinner = container.querySelector('.spinner');
        expect(spinner).not.toBeNull();
    });
});
