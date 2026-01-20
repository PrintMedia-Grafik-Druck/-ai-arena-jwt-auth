package com.terra.vibe.arena.rest;

import com.terra.vibe.arena.api.AdminAPI;
import com.terra.vibe.arena.config.AdminConfigLoader;
import com.terra.vibe.arena.pojo.AdminConfig;
import com.terra.vibe.arena.pojo.ContestState;
import com.terra.vibe.arena.pojo.PermanentState;
import com.terra.vibe.arena.pojo.User;
import com.terra.vibe.arena.pojo.ProblemMetadata;
import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import java.io.IOException;
import java.util.Hashtable;
import java.util.List;

/**
 * REST Resource for Admin API operations.
 * Exposes endpoints for managing contests and users.
 */
@Path("/admin")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AdminResource {

    // Ideally, AdminAPI would be injected using a DI framework (e.g., HK2, Spring,
    // Guice)
    // For simplicity in this example, we'll instantiate it directly.
    private final AdminAPI adminAPI;

    public AdminResource() {
        this.adminAPI = new AdminAPI();
        // You might want to configure the root path here or externalize it
        // For example: adminAPI.setRoot("/path/to/your/arena/data");
        // For demonstration, it uses its default "C:/Users/adamm/arena"
    }

    /**
     * Retrieves all contests.
     * GET /api/admin/contests
     * 
     * @return A list of all ContestState objects.
     */
    @GET
    @Path("/contests")
    public Response getAllContests() {
        try {
            java.util.List<ContestState> contests = adminAPI.getAllContestsAsList();
            return Response.ok(contests).build();
        } catch (IOException e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\":\"" + e.getMessage() + "\"}")
                    .build();
        }
    }

    /**
     * Creates a new contest.
     * POST /api/admin/contests/{contestId}/new
     * 
     * @param contestId             The ID of the new contest.
     * @param contestLocalStartTime The start time of the contest in milliseconds.
     * @param contestLength         The length of the contest in milliseconds.
     * @param problemMetadata       A string containing problem metadata (e.g., JSON
     *                              string).
     * @return Response indicating success or failure.
     */
    @POST
    @Path("/contests/{contestId}/new")
    public Response newContest(
            @PathParam("contestId") String contestId,
            @QueryParam("startTime") long contestLocalStartTime,
            @QueryParam("length") long contestLength,
            @QueryParam("problemMetadata") String problemMetadata) {
        System.out.println("Problem metadata from client:" + problemMetadata);
        try {
            adminAPI.newContest(contestId, contestLocalStartTime, contestLength, problemMetadata);
            return Response.ok("Contest " + contestId + " created successfully.").build();
        } catch (Exception e) {
            e.printStackTrace();
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("Server error creating contest: " + e.getMessage())
                    .build();
        }
    }

    /**
     * Retrieves the state of a specific contest.
     * GET /api/admin/contests/{contestId}/state
     * 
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
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("Contest state not found or server error: " + e.getMessage())
                    .build();
        }
    }

    /**
     * Retrieves the source folder contents for a specific contest, based on its
     * ProblemMetadata.
     * GET /api/admin/contests/{contestId}/srcContents
     * 
     * @param contestId The ID of the contest.
     * @return A Hashtable mapping file paths to file contents.
     */
    @GET
    @Path("/contests/{contestId}/srcContents")
    public Response getSrcContents(@PathParam("contestId") String contestId) {
        try {
            Hashtable<String, String> srcContents = adminAPI.getSrcFolderContents(contestId);
            return Response.ok(srcContents).build();
        } catch (IOException e) {
            e.printStackTrace();
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("Server error retrieving source contents: " + e.getMessage())
                    .build();
        }
    }

    /**
     * Retrieves the content of a single source file for a contest.
     * The file path is sent in the request body.
     * POST /api/admin/contests/{contestId}/srcFile
     * 
     * @param contestId The ID of the contest.
     * @param filePath  The path of the file to retrieve, sent in the request body.
     * @return The file content as a plain text response.
     */
    @POST
    @Path("/contests/{contestId}/srcFile")
    @Consumes(MediaType.TEXT_PLAIN)
    @Produces(MediaType.TEXT_PLAIN) // Indicate that the response is plain text
    public Response getSrcFileContent(
            @PathParam("contestId") String contestId,
            String filePath) {
        try {
            String fileContent = adminAPI.getSrcFileContent(contestId, filePath);
            return Response.ok(fileContent).build();
        } catch (IOException e) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("File not found: " + filePath)
                    .build();
        } catch (Exception e) {
            e.printStackTrace();
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("Server error retrieving file content: " + e.getMessage())
                    .build();
        }
    }

    /**
     * Registers a user for a specific contest.
     * POST /api/admin/contests/{contestId}/users/{userId}/register
     * 
     * @param contestId The ID of the contest.
     * @param userId    The ID of the user to register.
     * @return Response indicating success or failure.
     */
    @POST
    @Path("/contests/{contestId}/users/{userId}/register")
    public Response registerUser(
            @PathParam("contestId") String contestId,
            @PathParam("userId") String userId) {
        try {
            boolean already = adminAPI.registerUser(contestId, userId);
            if (already) {
                return Response.ok("User " + userId + " joined contest " + contestId + " successfully.").build();
            } else {
                return Response.ok("User " + userId + " registered for contest " + contestId + " successfully.")
                        .build();
            }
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
     * 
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

    /**
     * Retrieves admin configuration from properties file.
     * GET /api/admin/config
     * 
     * @return AdminConfig object containing default values for admin interface.
     */
    @GET
    @Path("/config")
    public Response getAdminConfig() {
        try {
            AdminConfig config = AdminConfigLoader.loadConfig();
            return Response.ok(config).build();
        } catch (IOException e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("Server error loading admin configuration: " + e.getMessage())
                    .build();
        }
    }
}
