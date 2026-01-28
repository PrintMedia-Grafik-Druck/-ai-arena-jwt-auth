package com.terra.vibe.arena.rest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mockito;

import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.core.Response;

import static org.junit.Assert.*;
import static org.mockito.Mockito.when;

public class AuthenticationResourceTest {

    private AuthenticationResource resource;
    private ObjectMapper objectMapper;
    
    // Valid JWT Token (exp: Jahr 2030)
    /**
     * SECURITY NOTE: Test tokens for unit testing only
     * These are NOT real tokens and contain no sensitive data.
     * Used only for JWT format validation in test environment.
     * DO NOT use in production code.
     */

    private static final String VALID_TOKEN = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJ0ZXN0dXNlciIsImVtYWlsIjoidGVzdEB0ZXN0LmNvbSIsInJvbGUiOiJ1c2VyIiwidXNlcklkIjoiMTIzIiwiZXhwIjoxODkzNDU2MDAwfQ.X";
    
    // Expired Token (exp: Jahr 2020)
    private static final String EXPIRED_TOKEN = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJ0ZXN0dXNlciIsImV4cCI6MTU3NzgzNjgwMH0.X";

    @Before
    public void setUp() {
        resource = new AuthenticationResource();
        objectMapper = new ObjectMapper();
    }

    private HttpServletRequest createMockRequest(String authHeader) {
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        when(request.getHeader("Authorization")).thenReturn(authHeader);
        return request;
    }

    @Test
    public void testGetAuthenticationStatus_ValidToken() throws Exception {
        HttpServletRequest request = createMockRequest("Bearer " + VALID_TOKEN);
        
        Response response = resource.getAuthenticationStatus(request);
        
        assertEquals(200, response.getStatus());
        
        String json = objectMapper.writeValueAsString(response.getEntity());
        JsonNode node = objectMapper.readTree(json);
        
        assertTrue(node.get("authenticated").asBoolean());
        assertNotNull(node.get("user"));
    }

    @Test
    public void testGetAuthenticationStatus_MissingToken() throws Exception {
        HttpServletRequest request = createMockRequest(null);
        
        Response response = resource.getAuthenticationStatus(request);
        
        assertEquals(401, response.getStatus());
        
        String json = objectMapper.writeValueAsString(response.getEntity());
        JsonNode node = objectMapper.readTree(json);
        
        assertFalse(node.get("authenticated").asBoolean());
        assertTrue(node.get("error").asText().contains("Missing"));
    }

    @Test
    public void testGetAuthenticationStatus_InvalidToken() throws Exception {
        HttpServletRequest request = createMockRequest("Bearer invalid.token.here");
        
        Response response = resource.getAuthenticationStatus(request);
        
        assertEquals(401, response.getStatus());
    }

    @Test
    public void testGetAuthenticationStatus_ExpiredToken() throws Exception {
        HttpServletRequest request = createMockRequest("Bearer " + EXPIRED_TOKEN);
        
        Response response = resource.getAuthenticationStatus(request);
        
        assertEquals(401, response.getStatus());
    }

    @Test
    public void testGetUserProfile_ValidToken() throws Exception {
        HttpServletRequest request = createMockRequest("Bearer " + VALID_TOKEN);
        
        Response response = resource.getUserProfile(request);
        
        assertEquals(200, response.getStatus());
        
        String json = objectMapper.writeValueAsString(response.getEntity());
        JsonNode profile = objectMapper.readTree(json);
        
        assertEquals("testuser", profile.get("username").asText());
    }

    @Test
    public void testGetUserProfile_MissingToken() throws Exception {
        HttpServletRequest request = createMockRequest(null);
        
        Response response = resource.getUserProfile(request);
        
        assertEquals(401, response.getStatus());
    }

    @Test
    public void testRefreshToken_ValidToken() throws Exception {
        HttpServletRequest request = createMockRequest("Bearer " + VALID_TOKEN);
        
        Response response = resource.refreshToken(request);
        
        assertEquals(200, response.getStatus());
        
        String json = objectMapper.writeValueAsString(response.getEntity());
        JsonNode node = objectMapper.readTree(json);
        
        assertNotNull(node.get("message"));
        assertNotNull(node.get("user"));
    }

    @Test
    public void testRefreshToken_MissingToken() throws Exception {
        HttpServletRequest request = createMockRequest(null);
        
        Response response = resource.refreshToken(request);
        
        assertEquals(401, response.getStatus());
    }

    @Test
    public void testRefreshToken_InvalidToken() throws Exception {
        HttpServletRequest request = createMockRequest("Bearer invalid");
        
        Response response = resource.refreshToken(request);
        
        assertEquals(401, response.getStatus());
    }
}
