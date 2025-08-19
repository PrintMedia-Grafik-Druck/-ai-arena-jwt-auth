package com.example.vibecoder;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;

import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path; // Correct JAX-RS Path import
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths; // Use Paths for file operations
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

// This class will be a Jersey (JAX-RS) resource, accessible via HTTP.
// The base path for all methods in this class will now be /state.
// Combined with your application's base path (e.g., /api), the full path will be /api/state.
@Path("/ui-state")
public class UiStateResource {

    private static final Logger LOGGER = Logger.getLogger(UiStateResource.class.getName());
    // The name of the file where UI state will be stored.
    // This file will be created in the current working directory of your application.
    private static final String UI_STATE_FILE_NAME = "uiState.json";
    // ObjectMapper is a thread-safe object that converts Java objects to JSON and vice versa.
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Handles POST requests to save the UI state.
     * The client should send a JSON payload containing 'userId' and 'uiState'.
     *
     * Example Request Body:
     * {
     * "userId": "user123",
     * "uiState": {
     * "theme": "dark",
     * "sidebarOpen": true,
     * "lastViewedPage": "/dashboard"
     * }
     * }
     *
     * @param requestBody A Map representing the incoming JSON request body.
     * It's expected to contain "userId" (String) and "uiState" (Map<String, Object>).
     * @return A Jersey Response object indicating success or failure.
     */
    @POST // This method responds to HTTP POST requests.
    @Path("/save-ui-state") // The specific path for this endpoint: /state/save-ui-state
    @Consumes(MediaType.APPLICATION_JSON) // This endpoint consumes JSON data.
    @Produces(MediaType.APPLICATION_JSON) // This endpoint produces JSON responses.
    public Response saveUiState(Map<String, Object> requestBody) {
        // Log the initiation of the save request.
        LOGGER.info("Received request to save UI state.");

        // Extract userId and uiState from the incoming request JSON.
        String userId = (String) requestBody.get("userId");
        // Cast uiState to a Map<String, Object>. Jackson should handle the conversion.
        Map<String, Object> uiState = (Map<String, Object>) requestBody.get("uiState");

        // Basic validation for required parameters.
        if (userId == null || userId.isEmpty() || uiState == null) {
            LOGGER.warning("Bad Request: 'userId' or 'uiState' is missing.");
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\": \"'userId' and 'uiState' are required in the request body.\"}")
                    .header("Access-Control-Allow-Origin", "*") // CORS header
                    .header("Access-Control-Allow-Methods", "POST, OPTIONS") // CORS header
                    .header("Access-Control-Allow-Headers", "Content-Type, Authorization") // CORS header
                    .build();
        }

        try {
            // Define the path to the UI state file.
            // This will create/access the file in the directory where your application is run.
            java.nio.file.Path filePath = Paths.get(UI_STATE_FILE_NAME);

            // Write the uiState Map as JSON to the specified file.
            // ObjectMapper automatically handles converting the Map to JSON.
            objectMapper.writeValue(filePath.toFile(), uiState);

            LOGGER.info("UI State for user " + userId + " saved to " + filePath.toAbsolutePath());

            // Return a successful response.
            return Response.ok("{\"message\": \"UI State saved successfully.\"}")
                    .header("Access-Control-Allow-Origin", "*")
                    .header("Access-Control-Allow-Methods", "POST, OPTIONS")
                    .header("Access-Control-Allow-Headers", "Content-Type, Authorization")
                    .build();

        } catch (IOException e) {
            // Log the error if file writing fails.
            LOGGER.severe("Error saving UI State for user " + userId + ": " + e.getMessage());
            // Return an internal server error response.
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\": \"Failed to save UI State: " + e.getMessage() + "\"}")
                    .header("Access-Control-Allow-Origin", "*")
                    .header("Access-Control-Allow-Methods", "POST, OPTIONS")
                    .header("Access-Control-Allow-Headers", "Content-Type, Authorization")
                    .build();
        }
    }

    /**
     * Handles GET requests to load the UI state for a specific user.
     * The user ID is passed as a path parameter.
     *
     * Example Request URL:
     * GET /api/state/ui-state/user123
     *
     * @param userId The ID of the user whose UI state is to be loaded, extracted from the URL.
     * @return A Jersey Response object containing the loaded UI state as JSON, or an empty object if not found.
     */
    @GET // This method responds to HTTP GET requests.
    @Path("/ui-state/{userId}") // The specific path for this endpoint: /state/ui-state/{userId}
    @Produces(MediaType.APPLICATION_JSON) // This endpoint produces JSON responses.
    public Response loadUiState(@PathParam("userId") String userId) {
        // Log the initiation of the load request.
        LOGGER.info("Received request to load UI state for user: " + userId);

        // Basic validation for the user ID.
        if (userId == null || userId.isEmpty()) {
            LOGGER.warning("Bad Request: 'userId' is missing from path.");
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\": \"'userId' path parameter is required.\"}")
                    .header("Access-Control-Allow-Origin", "*")
                    .header("Access-Control-Allow-Methods", "GET, OPTIONS")
                    .header("Access-Control-Allow-Headers", "Content-Type, Authorization")
                    .build();
        }

        try {
            // Define the path to the UI state file.
            java.nio.file.Path filePath = Paths.get(UI_STATE_FILE_NAME);

            // Check if the UI state file exists.
            if (Files.exists(filePath)) {
                // Read the JSON content from the file into a HashMap.
                Map<String, Object> uiState = objectMapper.readValue(filePath.toFile(), HashMap.class);
                LOGGER.info("UI State loaded for user " + userId + " from " + filePath.toAbsolutePath());
                // Return the loaded UI state as a JSON response.
                return Response.ok(objectMapper.writeValueAsString(uiState))
                        .header("Access-Control-Allow-Origin", "*")
                        .header("Access-Control-Allow-Methods", "GET, OPTIONS")
                        .header("Access-Control-Allow-Headers", "Content-Type, Authorization")
                        .build();
            } else {
                // If the file doesn't exist, log it and return an empty JSON object.
                // An empty object is often better than a 404 for "no state yet."
                LOGGER.info("No UI state file found for user " + userId + ". Returning empty state.");
                return Response.ok("{}") // Return empty JSON object
                        .header("Access-Control-Allow-Origin", "*")
                        .header("Access-Control-Allow-Methods", "GET, OPTIONS")
                        .header("Access-Control-Allow-Headers", "Content-Type, Authorization")
                        .build();
            }
        } catch (JsonProcessingException e) {
            // Handle issues with JSON parsing (e.g., corrupted file).
            LOGGER.severe("Error parsing UI State file for user " + userId + ": " + e.getMessage());
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\": \"Failed to parse UI State: " + e.getMessage() + "\"}")
                    .header("Access-Control-Allow-Origin", "*")
                    .header("Access-Control-Allow-Methods", "GET, OPTIONS")
                    .header("Access-Control-Allow-Headers", "Content-Type, Authorization")
                    .build();
        } catch (IOException e) {
            // Handle other I/O errors (e.g., file access issues).
            LOGGER.severe("Error reading UI State file for user " + userId + ": " + e.getMessage());
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\": \"Failed to load UI State due to I/O error: " + e.getMessage() + "\"}")
                    .header("Access-Control-Allow-Origin", "*")
                    .header("Access-Control-Allow-Methods", "GET, OPTIONS")
                    .header("Access-Control-Allow-Headers", "Content-Type, Authorization")
                    .build();
        }
    }
}
