package com.terra.vibe.arena.rest;

import com.terra.vibe.arena.api.AdminAPI;
import com.terra.vibe.arena.api.ContestantAPI;
import com.terra.vibe.arena.config.ArenaConfig;
import com.terra.vibe.arena.pojo.ArenaState;
import com.terra.vibe.arena.pojo.PermanentState;
import com.terra.vibe.arena.pojo.ProblemMetadata;
import com.terra.vibe.arena.pojo.ProblemState;
import com.terra.vibe.arena.pojo.transport.AIReply;
import com.terra.vibe.arena.pojo.transport.PromptResponse;
import com.terra.vibe.arena.pojo.transport.SubmitResponse;
import com.terra.vibe.arena.pojo.transport.TestResponse;
import com.terra.vibe.arena.pojo.CurrentContest;
import com.terra.vibe.arena.pojo.ContestState;
import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import java.io.IOException;

/**
 * REST Resource for Contestant API operations.
 * Exposes endpoints for users to interact with contests, problems, and
 * submissions.
 */
@Path("/contestant")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON) // This applies to all methods by default
public class ContestantResource {

    // In a real application, these would ideally be injected (e.g., using CDI or
    // Spring)
    // or managed as singletons for efficiency and proper lifecycle.
    // For this example, we'll create them per request or use a simplified approach.
    private final AdminAPI adminAPI;
    // Assuming a default/dummy ArenaState config for ContestantAPI initialization
    private final ArenaState DEFAULT_ARENA_CONFIG = new ArenaState();

    public ContestantResource() {
        this.adminAPI = new AdminAPI(); // Instantiate AdminAPI
        // DEFAULT_ARENA_CONFIG could be loaded from a config file in a real app
        DEFAULT_ARENA_CONFIG.cAccuracyBonus = 100;
        DEFAULT_ARENA_CONFIG.cMaxProblemSpeed = 300; // 5 minutes
        DEFAULT_ARENA_CONFIG.cMaxPrompts = 5;
        DEFAULT_ARENA_CONFIG.cMaxPromptSpeed = 60; // 1 minute
    }

    /**
     * Helper to get a ContestantAPI instance, as it needs contestId from path.
     * First checks if one exists in AdminAPI.contestantAPIs (set when contest was
     * created).
     * If not, creates one with config derived from the persisted ContestState.
     * 
     * @param contestId The contest ID.
     * @return A ContestantAPI instance with correct contest-specific configuration.
     */
    private ContestantAPI getContestantAPI(String contestId) {
        // First, try to get the existing ContestantAPI from the admin's map
        // (this is set when contest is created via AdminAPI.newContest)
        ContestantAPI existing = AdminAPI.contestantAPIs.get(contestId);
        if (existing != null) {
            return existing;
        }

        // If not in map (e.g., after server restart), load config from persisted
        // ContestState
        try {
            ContestState contestState = adminAPI.getContestState(contestId);
            if (contestState != null) {
                // Calculate cMaxProblemSpeed from the persisted contest times
                long contestLength = contestState.endTimeMillis - contestState.startTimeMillis;
                ArenaState config = new ArenaState();
                config.cAccuracyBonus = 50;
                config.cMaxProblemSpeed = (int) (contestLength / 1000L);
                config.cMaxPrompts = 10;
                config.cMaxPromptSpeed = 180;

                ContestantAPI ca = new ContestantAPI(adminAPI, ArenaConfig.getDataRoot(), contestId, config);
                // Cache it for future requests
                AdminAPI.contestantAPIs.put(contestId, ca);
                return ca;
            }
        } catch (Exception e) {
            System.err.println("Failed to load contest state for " + contestId + ": " + e.getMessage());
        }

        // Fallback to default config if contest state can't be loaded
        return new ContestantAPI(adminAPI, ArenaConfig.getDataRoot(), contestId, DEFAULT_ARENA_CONFIG);
    }

    /**
     * Retrieves the current or next upcoming contest.
     * GET /api/contestant/contests/current
     *
     * @return A JSON object containing the current contest's name and start time,
     *         or a 404 Not Found response if no active or upcoming contest is
     *         found.
     */
    @GET
    @Path("/contests/current")
    public Response getCurrentContest() {
        try {
            CurrentContest result = adminAPI.getCurrentContest();
            if (result != null) {
                return Response.ok(result).build();
            } else {
                return Response.status(Response.Status.NOT_FOUND)
                        .entity("No active or upcoming contest found.")
                        .build();
            }
        } catch (IOException e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("Server error retrieving current contest: " + e.getMessage())
                    .build();
        }
    }

    /**
     * Retrieves the arena state for a specific user in a contest.
     * GET /api/contestant/contests/{contestId}/users/{userId}/arenaState
     * 
     * @param contestId The ID of the contest.
     * @param userId    The ID of the user.
     * @return The ArenaState object.
     */
    @GET
    @Path("/contests/{contestId}/users/{userId}/arenaState")
    public Response getArenaState(
            @PathParam("contestId") String contestId,
            @PathParam("userId") String userId) {
        try {
            ArenaState arenaState = getContestantAPI(contestId).getArenaState(userId);
            System.out.println("Reading arena state for " + userId + ":\n" + arenaState);
            return Response.ok(arenaState).build();
        } catch (IOException e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("Server error retrieving arena state: " + e.getMessage())
                    .build();
        }
    }

    /**
     * Retrieves the problem metadata.
     * GET /api/contestant/problem/metadata/{contestId}
     *
     * @param contestId The ID of the contest.
     * @return The ProblemMetadata object.
     */
    @GET
    @Path("/problem/metadata/{contestId}") // Updated path to include contestId
    public Response getProblemMetadata(@PathParam("contestId") String contestId) {
        try {
            // Get problemMetadata from the ContestState via AdminAPI
            ProblemMetadata problemMetadata = adminAPI.getContestState(contestId).problemMetadata;
            return Response.ok(problemMetadata).build();
        } catch (IOException e) {
            e.printStackTrace(); // Log the stack trace for debugging
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("Server error retrieving problem metadata: " + e.getMessage())
                    .build();
        }
    }

    /**
     * Retrieves the problem state for a specific user.
     * GET /api/contestant/contests/{contestId}/users/{userId}/problemState
     * 
     * @param contestId The ID of the contest.
     * @param userId    The ID of the user.
     * @return The ProblemState object.
     */
    @GET
    @Path("/contests/{contestId}/users/{userId}/problemState")
    public Response getProblemState(
            @PathParam("contestId") String contestId,
            @PathParam("userId") String userId) {
        try {
            ProblemState problemState = getContestantAPI(contestId).getProblemState(userId);
            return Response.ok(problemState).build();
        } catch (IOException e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("Server error retrieving problem state: " + e.getMessage())
                    .build();
        }
    }

    /**
     * Retrieves the permanent state for a specific user.
     * GET /api/contestant/contests/{contestId}/users/{userId}/permanentState
     * 
     * @param contestId The ID of the contest.
     * @param userId    The ID of the user.
     * @return The PermanentState object.
     */
    @GET
    @Path("/contests/{contestId}/users/{userId}/permanentState")
    public Response getPermanentState(
            @PathParam("contestId") String contestId,
            @PathParam("userId") String userId) {
        try {
            PermanentState permanentState = getContestantAPI(contestId).getPermanentState(userId);
            return Response.ok(permanentState).build();
        } catch (IOException e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("Server error retrieving permanent state: " + e.getMessage())
                    .build();
        }
    }

    /**
     * Submits a prompt for a user.
     * POST /api/contestant/contests/{contestId}/users/{userId}/prompt
     * 
     * @param contestId The ID of the contest.
     * @param userId    The ID of the user.
     * @param prompt    The prompt text to submit.
     * @return The PromptResponse object.
     */
    @POST
    @Path("/contests/{contestId}/users/{userId}/prompt")
    @Consumes(MediaType.TEXT_PLAIN) // <--- ADDED THIS LINE
    public Response prompt(
            @PathParam("contestId") String contestId,
            @PathParam("userId") String userId,
            String prompt) { // prompt is a simple String in the request body
        try {
            PromptResponse response = getContestantAPI(contestId).prompt(userId, prompt);
            return Response.ok(response).build();
        } catch (IOException | InterruptedException e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("Server error during prompt submission: " + e.getMessage())
                    .build();
        }
    }

    /**
     * Submits an AI reply for testing.
     * POST /api/contestant/contests/{contestId}/users/{userId}/test
     * 
     * @param contestId The ID of the contest.
     * @param userId    The ID of the user.
     * @param aiReply   The AIReply object from the request body.
     * @return The TestResponse object.
     */
    @POST
    @Path("/contests/{contestId}/users/{userId}/test")
    public Response test(
            @PathParam("contestId") String contestId,
            @PathParam("userId") String userId,
            AIReply aiReply) { // AIReply expected as JSON in request body
        try {
            TestResponse response = getContestantAPI(contestId).test(userId, aiReply);
            return Response.ok(response).build();
        } catch (IOException e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("Server error during test submission: " + e.getMessage())
                    .build();
        }
    }

    /**
     * Submits a final solution for a user.
     * POST /api/contestant/contests/{contestId}/users/{userId}/submit
     * 
     * @param contestId The ID of the contest.
     * @param userId    The ID of the user.
     * @return The SubmitResponse object.
     */
    @POST
    @Path("/contests/{contestId}/users/{userId}/submit")
    public Response submit(
            @PathParam("contestId") String contestId,
            @PathParam("userId") String userId) {
        try {
            SubmitResponse response = getContestantAPI(contestId).submit(userId);
            return Response.ok(response).build();
        } catch (IOException e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("Server error during submission: " + e.getMessage())
                    .build();
        }
    }
}
