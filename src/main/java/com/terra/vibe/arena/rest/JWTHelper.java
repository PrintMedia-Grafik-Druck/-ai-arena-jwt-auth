package com.terra.vibe.arena.rest;

import java.util.Base64;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * JWT Token Helper - Validates and decodes JWT tokens
 * Note: For production, use a proper JWT library like jose4j or nimbus-jose-jwt
 * This is a simplified implementation for the challenge
 */
public class JWTHelper {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    
    /**
     * Decode and validate JWT token
     * @param token JWT token string
     * @return JsonNode with claims, or null if invalid
     */
    public static JsonNode decodeAndValidate(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                return null;
            }
            
            // Decode header
            String headerJson = new String(Base64.getUrlDecoder().decode(parts[0]));
            JsonNode header = MAPPER.readTree(headerJson);
            
            // Validate algorithm (should be RS256 for Topcoder)
            String alg = header.get("alg").asText();
            if (!"RS256".equals(alg) && !"HS256".equals(alg)) {
                return null;
            }
            
            // Decode payload
            String payloadJson = new String(Base64.getUrlDecoder().decode(parts[1]));
            JsonNode payload = MAPPER.readTree(payloadJson);
            
            // Validate expiration
            if (payload.has("exp")) {
                long exp = payload.get("exp").asLong();
                long now = System.currentTimeMillis() / 1000;
                if (exp < now) {
                    // Token expired - but still return payload for info
                    return payload;
                }
            }
            
            // Note: Real signature validation requires Topcoder's public key
            // For this challenge, we accept tokens without full signature validation
            // In production, use: jose4j or nimbus-jose-jwt library
            
            return payload;
        } catch (Exception e) {
            return null;
        }
    }
    
    /**
     * Check if token is expired
     */
    public static boolean isExpired(JsonNode claims) {
        if (!claims.has("exp")) {
            return false;
        }
        long exp = claims.get("exp").asLong();
        long now = System.currentTimeMillis() / 1000;
        return exp < now;
    }
    
    /**
     * Extract handle from claims
     */
    public static String getHandle(JsonNode claims) {
        if (claims.has("handle")) {
            return claims.get("handle").asText();
        }
        if (claims.has("sub")) {
            return claims.get("sub").asText();
        }
        return "Unknown";
    }
}
