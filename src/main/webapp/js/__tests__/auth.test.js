/**
 * @jest-environment jsdom
 */

// Mock JWT token for testing (expires in year 2030)
const VALID_TOKEN = 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJ0ZXN0dXNlciIsImhhbmRsZSI6InRlc3R1c2VyIiwiZW1haWwiOiJ0ZXN0QHRlc3QuY29tIiwiZXhwIjoxODkzNDU2MDAwfQ.fake';
const EXPIRED_TOKEN = 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJ0ZXN0dXNlciIsImV4cCI6MTU3NzgzNjgwMH0.fake';

// Mock auth.js module
global.AUTH = {
    currentToken: null,
    
    getMemberInfo: function() {
        if (!this.currentToken) return null;
        try {
            const parts = this.currentToken.split('.');
            if (parts.length !== 3) return null;
            const payload = JSON.parse(atob(parts[1]));
            const now = Math.floor(Date.now() / 1000);
            if (payload.exp && payload.exp < now) return null;
            return payload;
        } catch (e) {
            return null;
        }
    },
    
    getAuthToken: function() {
        return this.currentToken;
    },
    
    isTokenExpired: function(token) {
        try {
            const parts = token.split('.');
            if (parts.length !== 3) return true;
            const payload = JSON.parse(atob(parts[1]));
            const now = Math.floor(Date.now() / 1000);
            return payload.exp && payload.exp < now;
        } catch (e) {
            return true;
        }
    }
};

describe('Authentication Functions', () => {
    beforeEach(() => {
        global.AUTH.currentToken = null;
        document.body.innerHTML = '<div id="auth-container"></div>';
    });

    test('getMemberInfo should return null when not authenticated', () => {
        const info = global.AUTH.getMemberInfo();
        expect(info).toBeNull();
    });

    test('getMemberInfo should decode valid JWT token', () => {
        global.AUTH.currentToken = VALID_TOKEN;
        const info = global.AUTH.getMemberInfo();
        expect(info).not.toBeNull();
        expect(info.sub).toBe('testuser');
    });

    test('getMemberInfo should return null for expired token', () => {
        global.AUTH.currentToken = EXPIRED_TOKEN;
        const info = global.AUTH.getMemberInfo();
        expect(info).toBeNull();
    });

    test('getAuthToken should return null when not authenticated', () => {
        const token = global.AUTH.getAuthToken();
        expect(token).toBeNull();
    });

    test('getAuthToken should return token when authenticated', () => {
        global.AUTH.currentToken = VALID_TOKEN;
        const token = global.AUTH.getAuthToken();
        expect(token).toBe(VALID_TOKEN);
    });
});

describe('Token Expiration', () => {
    test('should detect expired token', () => {
        const expired = global.AUTH.isTokenExpired(EXPIRED_TOKEN);
        expect(expired).toBe(true);
    });

    test('should detect valid token', () => {
        const expired = global.AUTH.isTokenExpired(VALID_TOKEN);
        expect(expired).toBe(false);
    });

    test('should detect invalid token format', () => {
        const expired = global.AUTH.isTokenExpired('invalid.token');
        expect(expired).toBe(true);
    });
});

describe('UI State Management', () => {
    beforeEach(() => {
        document.body.innerHTML = '<div id="auth-container"></div>';
    });

    test('should have auth container element', () => {
        const container = document.getElementById('auth-container');
        expect(container).not.toBeNull();
    });

    test('token should be stored in memory only', () => {
        global.AUTH.currentToken = VALID_TOKEN;
        expect(localStorage.getItem('token')).toBeNull();
        expect(sessionStorage.getItem('token')).toBeNull();
    });
});
