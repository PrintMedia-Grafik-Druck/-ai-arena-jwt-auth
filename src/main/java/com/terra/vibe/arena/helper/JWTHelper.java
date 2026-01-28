package com.terra.vibe.arena.helper;

import java.io.IOException;
import java.security.*;
import java.security.spec.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class JWTHelper {
    private static final String TOPCODER_PUBLIC_KEY_PEM = "MIIDBzCCAe+gAwIBAgIJOKX5yBjJFXaiMA0GCSqGSIb3DQEBCwUAMCExHzAdBgNVBAMTFnRvcGNvZGVyLWRldi5hdXRoMC5jb20wHhcNMjAwMzE4MTIwOTE2WhcNMzMxMTI1MTIwOTE2WjAhMR8wHQYDVQQDExZ0b3Bjb2Rlci1kZXYuYXV0aDAuY29tMIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA2i/Yfsu47BbV4qTnWaQ+/bdw7T8ocdNAUogiYsSNqe2Qfr3X6zQNt+1dhip4MF5MCs51OgAUyJjvztyUgyjBukkpPnYpw5DsDAhNSEGnEjSWtPOUjecKQaoHeyfvfGajTptRLJ0edKmslPW+w62ibbQtqbW26c5Ei+tgyQHmOM05T2gPPJPkUQ9DvDavk5yNu/kyNVse/T7Jv25IVNHb2zQNSpILadL8yB7l3A2ZIA3nm1wchxr9Dkmz7tILbo8pi/tqsYGEKO5lkQGHxMGrycJ6e8C09VE8iIGpsrbgokv3couRjP6vNoBb3sgk4873G7P3STCiyhQIJN5HuuohKwIDAQAB";
    private static final PublicKey PUBLIC_KEY;
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final String JWT_ALGORITHM = "RS256";
    private static final String SIGNATURE_ALGORITHM = "SHA256withRSA";
    private static final String[] REQUIRED_CLAIMS = {"sub", "userId", "handle"};
    
    static {
        try {
            PUBLIC_KEY = loadPublicKey();
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize public key", e);
        }
    }

    public static JsonNode decodeAndValidate(String token) {
        if (token == null || token.isEmpty()) {
            throw new SecurityException("Invalid token");
        }

        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new SecurityException("Malformed token structure");
        }

        String headerB64 = parts[0];
        String payloadB64 = parts[1];
        String signatureB64 = parts[2];

        JsonNode header = parseBase64Json(headerB64);
        if (!JWT_ALGORITHM.equals(header.path("alg").asText())) {
            throw new SecurityException("Unsupported algorithm");
        }

        byte[] signature;
        try {
            signature = Base64.getUrlDecoder().decode(signatureB64);
        } catch (IllegalArgumentException e) {
            throw new SecurityException("Invalid signature encoding");
        }

        if (!verifySignature(headerB64, payloadB64, signature)) {
            throw new SecurityException("Signature verification failed");
        }

        JsonNode payload = parseBase64Json(payloadB64);
        
        if (!validateExpiration(payload)) {
            throw new SecurityException("Token expired");
        }
        
        if (!validateClaims(payload)) {
            throw new SecurityException("Missing required claims");
        }

        return payload;
    }

    public static String getSubject(String token) {
        JsonNode payload = decodeAndValidate(token);
        return payload.path("sub").asText();
    }

    public static boolean isExpired(String token) {
        try {
            JsonNode payload = decodeAndValidate(token);
            return !validateExpiration(payload);
        } catch (Exception e) {
            return true;
        }
    }

    public static boolean verifySignature(String headerB64, String payloadB64, byte[] signature) {
        if (headerB64 == null || payloadB64 == null || signature == null) {
            return false;
        }

        try {
            Signature verifier = Signature.getInstance(SIGNATURE_ALGORITHM);
            verifier.initVerify(PUBLIC_KEY);
            verifier.update((headerB64 + "." + payloadB64).getBytes(StandardCharsets.UTF_8));
            return verifier.verify(signature);
        } catch (Exception e) {
            return false;
        }
    }

    public static PublicKey loadPublicKey() throws NoSuchAlgorithmException, InvalidKeySpecException {
        String pemContent = TOPCODER_PUBLIC_KEY_PEM
            .replace("-----BEGIN PUBLIC KEY-----", "")
            .replace("-----END PUBLIC KEY-----", "")
            .replace("-----BEGIN CERTIFICATE-----", "")
            .replace("-----END CERTIFICATE-----", "")
            .replaceAll("\\s+", "");
        
        byte[] keyBytes = Base64.getDecoder().decode(pemContent);
        return KeyFactory.getInstance("RSA")
            .generatePublic(new X509EncodedKeySpec(keyBytes));
    }

    public static boolean validateExpiration(JsonNode payload) {
        long currentTime = System.currentTimeMillis() / 1000;
        return payload.has("exp") && payload.path("exp").asLong() >= currentTime;
    }

    public static boolean validateClaims(JsonNode payload) {
        for (String claim : REQUIRED_CLAIMS) {
            if (!payload.has(claim) || payload.path(claim).asText().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static JsonNode parseBase64Json(String base64) {
        try {
            byte[] decoded = Base64.getUrlDecoder().decode(base64);
            return OBJECT_MAPPER.readTree(decoded);
        } catch (IOException e) {
            throw new SecurityException("Invalid token data format");
        }
    }
}
