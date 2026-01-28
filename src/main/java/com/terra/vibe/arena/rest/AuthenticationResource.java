package com.terra.vibe.arena.rest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.terra.vibe.arena.helper.JWTHelper;

import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.*;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

@Path("/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuthenticationResource {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    @GET
    @Path("/status")
    public Response getAuthenticationStatus(@Context HttpServletRequest request) {
        try {
            String token = extractToken(request);
            if (token == null) {
                return createErrorResponse("Missing or invalid Authorization header", 401);
            }

            JsonNode decoded = decodeToken(token);
            if (decoded == null) {
                return createErrorResponse("Invalid or expired token", 401);
            }

            ObjectNode response = objectMapper.createObjectNode();
            response.put("authenticated", true);
            response.set("user", decoded);

            return Response.ok(response).build();

        } catch (Exception e) {
            e.printStackTrace();
            return createErrorResponse("Authentication check failed", 500);
        }
    }

    @GET
    @Path("/profile")
    public Response getUserProfile(@Context HttpServletRequest request) {
        try {
            String token = extractToken(request);
            if (token == null) {
                return createErrorResponse("Missing or invalid Authorization header", 401);
            }

            JsonNode decoded = decodeToken(token);
            if (decoded == null) {
                return createErrorResponse("Invalid or expired token", 401);
            }

            ObjectNode profile = objectMapper.createObjectNode();
            
            if (decoded.has("sub")) {
                profile.put("username", decoded.get("sub").asText());
            }
            if (decoded.has("email")) {
                profile.put("email", decoded.get("email").asText());
            }
            if (decoded.has("role")) {
                profile.put("role", decoded.get("role").asText());
            }
            if (decoded.has("userId")) {
                profile.put("userId", decoded.get("userId").asText());
            }
            if (decoded.has("exp")) {
                profile.put("tokenExpiry", decoded.get("exp").asLong());
            }

            return Response.ok(profile).build();

        } catch (Exception e) {
            e.printStackTrace();
            return createErrorResponse("Failed to retrieve profile", 500);
        }
    }

    @POST
    @Path("/refresh")
    public Response refreshToken(@Context HttpServletRequest request) {
        try {
            String token = extractToken(request);
            if (token == null) {
                return createErrorResponse("Missing or invalid Authorization header", 401);
            }

            JsonNode decoded = decodeToken(token);
            if (decoded == null) {
                return createErrorResponse("Invalid or expired token", 401);
            }

            ObjectNode response = objectMapper.createObjectNode();
            response.put("message", "Token refresh functionality requires backend token generation");
            response.put("currentToken", token);
            response.set("user", decoded);

            return Response.ok(response).build();

        } catch (Exception e) {
            e.printStackTrace();
            return createErrorResponse("Token refresh failed", 500);
        }
    }

    private String extractToken(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            // Input validation: Check token format
            if (token != null && !token.trim().isEmpty() && token.split("\\.").length == 3) {
                return token;
            }
        }
        return null;
    }

    private JsonNode decodeToken(String token) {
        return JWTHelper.decodeAndValidate(token);
    }

    private Response createErrorResponse(String message, int status) {
        ObjectNode error = objectMapper.createObjectNode();
        error.put("error", message);
        error.put("authenticated", false);
        return Response.status(status).entity(error).build();
    }
}
