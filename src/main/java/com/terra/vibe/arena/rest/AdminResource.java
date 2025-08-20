package com.terra.vibe.arena.rest;

import com.terra.vibe.arena.api.AdminAPI;
import com.terra.vibe.arena.pojo.ContestState;
import com.terra.vibe.arena.pojo.PermanentState;
import javax.ws.rs.Consumes; // Changed from jakarta.ws.rs
import javax.ws.rs.GET;    // Changed from jakarta.ws.rs
import javax.ws.rs.POST;   // Changed from jakarta.ws.rs
import javax.ws.rs.Path;   // Changed from jakarta.ws.rs
import javax.ws.rs.PathParam; // Changed from jakarta.ws.rs
import javax.ws.rs.Produces;  // Changed from jakarta.ws.rs
import javax.ws.rs.QueryParam;  // Changed from jakarta.ws.rs
import javax.ws.rs.core.MediaType; // Changed from jakarta.ws.rs
import javax.ws.rs.core.Response; // Changed from jakarta.ws.rs

import java.io.IOException;
import java.util.Hashtable;
import java.util.List; // For List<String> output and List<User> registeredUsers in POJOs

/**
 * REST Resource for Admin API operations.
 * Exposes endpoints for managing contests and users.
 */
@Path("/admin")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AdminResource {

    // Ideally, AdminAPI would be injected using a DI framework (e.g., HK2, Spring, Guice)
    // For simplicity in this example, we'll instantiate it directly.
    private final AdminAPI adminAPI;

    public AdminResource() {
        this.adminAPI = new AdminAPI();
        // You might want to configure the root path here or externalize it
        // For example: adminAPI.setRoot("/path/to/your/arena/data");
        // For demonstration, it uses its default "C:/Users/adamm/arena"
    }

    /**
     * Creates a new contest.
     * POST /api/admin/contests/{contestId}/new
     * @param contestId The ID of the new contest.
     * @param contestLocalStartTime The start time of the contest in milliseconds.
     * @param contestLength The length of the contest in milliseconds.
     * @param problemMetadata A string containing problem metadata (e.g., JSON string).
     * @return Response indicating success or failure.
     */
    @POST
    @Path("/contests/{contestId}/new")
    public Response newContest(
            @PathParam("contestId") String contestId,
            @QueryParam("startTime") long contestLocalStartTime,
            @QueryParam("length") long contestLength,
            @QueryParam("problemMetadata") String problemMetadata) {
        try {
            adminAPI.newContest(contestId, contestLocalStartTime, contestLength, problemMetadata);
            return Response.ok("Contest " + contestId + " created successfully.").build();
        } catch (IllegalStateException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                           .entity("Error: " + e.getMessage())
                           .build();
        } catch (IOException e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                           .entity("Server error creating contest: " + e.getMessage())
                           .build();
        }
    }

    /**
     * Retrieves the state of a specific contest.
     * GET /api/admin/contests/{contestId}/state
     * @param contestId The ID of the contest.
     * @return The ContestState object.
     */
    @GET
    @Path("/contests/{contestId}/state")
    public Response getContestState(@PathParam("contestId") String contestId) {
        try {
            ContestState contestState = adminAPI.getContestState(contestId);
            return Response.ok(contestState).build();
        } catch (IOException e) {
            return Response.status(Response.Status.NOT_FOUND) // Or INTERNAL_SERVER_ERROR if other I/O issues
                           .entity("Contest state not found or server error: " + e.getMessage())
                           .build();
        }
    }

    /**
     * Registers a user for a specific contest.
     * POST /api/admin/contests/{contestId}/users/{userId}/register
     * @param contestId The ID of the contest.
     * @param userId The ID of the user to register.
     * @return Response indicating success or failure.
     */
    @POST
    @Path("/contests/{contestId}/users/{userId}/register")
    public Response registerUser(
            @PathParam("contestId") String contestId,
            @PathParam("userId") String userId) {
        try {
            adminAPI.registerUser(contestId, userId);
            return Response.ok("User " + userId + " registered for contest " + contestId + " successfully.").build();
        } catch (IllegalStateException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                           .entity("Error: " + e.getMessage())
                           .build();
        } catch (IOException e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                           .entity("Server error registering user: " + e.getMessage())
                           .build();
        }
    }

    /**
     * Retrieves permanent states for all registered users in a contest.
     * GET /api/admin/contests/{contestId}/permanentStates
     * @param contestId The ID of the contest.
     * @return A Hashtable mapping userId to PermanentState.
     */
    @GET
    @Path("/contests/{contestId}/permanentStates")
    public Response getPermanentStates(@PathParam("contestId") String contestId) {
        try {
            Hashtable<String, PermanentState> permanentStates = adminAPI.getPermanentStates(contestId);
            return Response.ok(permanentStates).build();
        } catch (IOException e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                           .entity("Server error retrieving permanent states: " + e.getMessage())
                           .build();
        }
    }
}
