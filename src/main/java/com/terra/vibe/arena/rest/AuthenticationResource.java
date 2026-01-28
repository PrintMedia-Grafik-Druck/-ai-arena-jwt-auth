package com.terra.vibe.arena.rest;

import javax.ws.rs.*;
import javax.ws.rs.core.*;
import javax.servlet.http.Cookie;
import java.util.Base64;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import java.io.IOException;

@Path("/api/auth")
public class AuthenticationResource {
    private static final OkHttpClient HTTP_CLIENT = new OkHttpClient();
    private static final ObjectMapper MAPPER = new ObjectMapper();

    @GET
    @Path("/status")
    @Produces(MediaType.APPLICATION_JSON)
    public javax.ws.rs.core.Response getStatus(@Context HttpHeaders headers) {
        try {
            String token = extractToken(headers);
            if (token == null) {
                return buildCorsResponse(javax.ws.rs.core.Response.status(401))
                    .entity("{\"error\":\"Missing token\"}").build();
            }

            JsonNode claims = decodeToken(token);
            if (claims == null) {
                return buildCorsResponse(javax.ws.rs.core.Response.status(401))
                    .entity("{\"error\":\"Invalid token\"}").build();
            }

            boolean authenticated = !isExpired(claims);
            String handle = claims.has("handle") ? claims.get("handle").asText() : 
                           claims.has("sub") ? claims.get("sub").asText() : "Unknown";

            String json = String.format("{\"authenticated\":%b,\"handle\":\"%s\"}", 
                                       authenticated, handle);
            return buildCorsResponse(javax.ws.rs.core.Response.ok()).entity(json).build();
        } catch (Exception e) {
            e.printStackTrace();
            return buildCorsResponse(javax.ws.rs.core.Response.status(500))
                .entity("{\"error\":\"Server error\"}").build();
        }
    }

    @GET
    @Path("/profile")
    @Produces(MediaType.APPLICATION_JSON)
    public javax.ws.rs.core.Response getProfile(@Context HttpHeaders headers) {
        try {
            String token = extractToken(headers);
            if (token == null) {
                return buildCorsResponse(javax.ws.rs.core.Response.status(401))
                    .entity("{\"error\":\"Missing token\"}").build();
            }

            JsonNode claims = decodeToken(token);
            if (claims == null || isExpired(claims)) {
                return buildCorsResponse(javax.ws.rs.core.Response.status(401))
                    .entity("{\"error\":\"Invalid token\"}").build();
            }

            String handle = claims.has("handle") ? claims.get("handle").asText() : 
                           claims.has("sub") ? claims.get("sub").asText() : "Unknown";
            
            // Fetch profile from Topcoder API
            JsonNode profile = fetchProfile(handle);
            
            String userId = profile != null && profile.has("userId") ? 
                          profile.get("userId").asText() : "";
            String email = profile != null && profile.has("email") ? 
                         profile.get("email").asText() : "";

            String json = String.format("{\"handle\":\"%s\",\"userId\":\"%s\",\"email\":\"%s\"}", 
                                       handle, userId, email);
            return buildCorsResponse(javax.ws.rs.core.Response.ok()).entity(json).build();
        } catch (Exception e) {
            e.printStackTrace();
            return buildCorsResponse(javax.ws.rs.core.Response.status(500))
                .entity("{\"error\":\"Server error\"}").build();
        }
    }

    @POST
    @Path("/refresh")
    @Produces(MediaType.APPLICATION_JSON)
    public javax.ws.rs.core.Response refreshToken(@Context HttpHeaders headers) {
        try {
            String token = extractToken(headers);
            if (token == null) {
                return buildCorsResponse(javax.ws.rs.core.Response.status(401))
                    .entity("{\"error\":\"Missing token\"}").build();
            }

            JsonNode claims = decodeToken(token);
            if (claims == null || isExpired(claims)) {
                return buildCorsResponse(javax.ws.rs.core.Response.status(401))
                    .entity("{\"error\":\"Expired token\"}").build();
            }

            // For now, return same token (real implementation would generate new one)
            String json = String.format("{\"token\":\"%s\"}", token);
            return buildCorsResponse(javax.ws.rs.core.Response.ok()).entity(json).build();
        } catch (Exception e) {
            e.printStackTrace();
            return buildCorsResponse(javax.ws.rs.core.Response.status(500))
                .entity("{\"error\":\"Server error\"}").build();
        }
    }

    @OPTIONS
    @Path("/{path:.*}")
    public javax.ws.rs.core.Response handleCors() {
        return buildCorsResponse(javax.ws.rs.core.Response.ok()).build();
    }

    private String extractToken(HttpHeaders headers) {
        // Try Authorization header first
        String auth = headers.getHeaderString("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            return auth.substring(7);
        }
        
        // Try V2 cookie
        javax.ws.rs.core.Cookie cookie = headers.getCookies().get("tcjwt");
        if (cookie != null) {
            return cookie.getValue();
        }
        
        return null;
    }

    private JsonNode decodeToken(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) return null;

            byte[] decodedBytes = Base64.getUrlDecoder().decode(parts[1]);
            String payload = new String(decodedBytes);
            return MAPPER.readTree(payload);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private boolean isExpired(JsonNode claims) {
        if (!claims.has("exp")) return false;
        long exp = claims.get("exp").asLong();
        long now = System.currentTimeMillis() / 1000;
        return exp < now;
    }

    private JsonNode fetchProfile(String handle) {
        try {
            Request request = new Request.Builder()
                .url("https://api.topcoder.com/v5/members/" + handle)
                .build();

            try (Response response = HTTP_CLIENT.newCall(request).execute()) {
                if (response.isSuccessful() && response.body() != null) {
                    return MAPPER.readTree(response.body().string());
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return null;
    }

    private javax.ws.rs.core.Response.ResponseBuilder buildCorsResponse(
            javax.ws.rs.core.Response.ResponseBuilder builder) {
        return builder
            .header("Access-Control-Allow-Origin", "*")
            .header("Access-Control-Allow-Methods", "GET, POST, OPTIONS")
            .header("Access-Control-Allow-Headers", "Authorization, Content-Type")
            .header("Access-Control-Max-Age", "3600");
    }
}
