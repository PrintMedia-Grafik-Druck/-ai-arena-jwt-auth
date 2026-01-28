package com.terra.vibe.arena.helper;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Base64;

public class JWTHelper {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    public static JsonNode decodeAndValidate(String token) {
        if (token == null || token.trim().isEmpty()) {
            return null;
        }

        try {
            String[] parts = token.split("\\.");
            
            if (parts.length != 3) {
                System.err.println("Invalid JWT format: expected 3 parts, got " + parts.length);
                return null;
            }

            String payload = parts[1];
            byte[] decodedBytes = Base64.getUrlDecoder().decode(payload);
            String decodedPayload = new String(decodedBytes);

            JsonNode payloadNode = objectMapper.readTree(decodedPayload);

            if (payloadNode.has("exp")) {
                long expiration = payloadNode.get("exp").asLong();
                long currentTime = System.currentTimeMillis() / 1000;
                
                if (currentTime > expiration) {
                    System.err.println("Token expired: " + expiration + " < " + currentTime);
                    return null;
                }
            }

            return payloadNode;

        } catch (Exception e) {
            System.err.println("JWT decode error: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    public static String getSubject(String token) {
        JsonNode decoded = decodeAndValidate(token);
        if (decoded != null && decoded.has("sub")) {
            return decoded.get("sub").asText();
        }
        return null;
    }

    public static boolean isExpired(String token) {
        JsonNode decoded = decodeAndValidate(token);
        return decoded == null;
    }
}
