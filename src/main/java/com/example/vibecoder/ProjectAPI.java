package com.example.vibecoder;

import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import com.example.vibecoder.VibeCoderAPI.ProjectItem;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Path("project")
public class ProjectAPI {

    static {
        VibeCoderAPI.createMavenProjectStructure();
        System.out.println("ALambda Warmer project structure initialized via static block.");
    }
    
    // if local
//    private static final String LAMBDA_WARMER_PROJECT_DIR = "c:\\Users\\adamm\\apache-tomcat-9.0.99-windows-x64\\apache-tomcat-9.0.99\\bin\\lambda-warmer-project";

    // if server
    private static final String LAMBDA_WARMER_PROJECT_DIR = "/opt/tomcat/bin/lambda-warmer-project";
    private static final String LAMBDA_WARMER_PROJECT_DIR_NAME = "lambda-warmer-project";
    private static final String TARGET_FILE_PATH = LAMBDA_WARMER_PROJECT_DIR + "/src/main/java/com/example/lambda/LambdaWarmUpManager.java"; // Server knows the path

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response getProjectStructure() {
        try {
            // Create a Path object for the root project directory
        	java.nio.file.Path projectRootPath = Paths.get(LAMBDA_WARMER_PROJECT_DIR);

            // Ensure the project root directory exists before trying to scan it
            if (!Files.exists(projectRootPath) || !Files.isDirectory(projectRootPath)) {
                System.err.println("Project directory not found or is not a directory: " + projectRootPath.toAbsolutePath());
                return Response.status(Response.Status.NOT_FOUND).entity("Project directory not found or invalid.").build();
            }

            // Call the refactored buildProjectStructure
            // The current path to scan is the project root itself, and it's also the root for relative path calculation
            List<ProjectItem> structure = VibeCoderAPI.buildProjectStructure(projectRootPath, projectRootPath);
            return Response.ok(structure).build();
        } catch (IOException e) {
            System.err.println("Error retrieving project structure: " + e.getMessage());
            e.printStackTrace(); // Print full stack trace for debugging
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR).entity("Failed to retrieve project structure due to an I/O error.").build();
        }
    }

    @GET
    @Path("file")
    @Produces(MediaType.TEXT_PLAIN)
    public Response getFileContent(@QueryParam("path") String relativeFilePath) {
        // relativeFilePath will be like "pom.xml" or "src/main/java/..."
        System.out.println("DEBUG: getFileContent received relativeFilePath: " + relativeFilePath);

        if (relativeFilePath == null || relativeFilePath.trim().isEmpty()) {
            System.err.println("ERROR: File path parameter is missing.");
            return Response.status(Response.Status.BAD_REQUEST).entity("File path parameter is missing.").build();
        }

        try {
            // 1. Get the absolute Path object for the project's root directory.
            // This is crucial: LAMBDA_WARMER_PROJECT_DIR is an absolute string.
            java.nio.file.Path projectRootPath = Paths.get(LAMBDA_WARMER_PROJECT_DIR);

            // 2. Resolve the incoming relativeFilePath against the project's absolute root.
            // This constructs the full, absolute path to the requested file.
            java.nio.file.Path requestedPath = projectRootPath.resolve(relativeFilePath);
            System.out.println("DEBUG: Constructed full path for request: " + requestedPath.toAbsolutePath());

            // 3. Security Check: Prevent directory traversal attacks.
            // Use toRealPath() to resolve any ".." or symbolic links, then ensure it's within the project root.
            java.nio.file.Path canonicalProjectRoot = projectRootPath.toRealPath();
            java.nio.file.Path canonicalRequestedPath = requestedPath.toRealPath();

            if (!canonicalRequestedPath.startsWith(canonicalProjectRoot)) {
                System.err.println("SECURITY ALERT: Attempted access outside project root: " + canonicalRequestedPath);
                return Response.status(Response.Status.FORBIDDEN).entity("Access denied: Invalid file path.").build();
            }

            // 4. Validate file existence, type, and readability.
            if (!Files.exists(requestedPath)) {
                System.err.println("ERROR: Requested file does not exist: " + requestedPath.toAbsolutePath());
                return Response.status(Response.Status.NOT_FOUND).entity("File not found on server.").build();
            }
            if (!Files.isRegularFile(requestedPath)) {
                System.err.println("ERROR: Path is not a regular file (e.g., it's a directory): " + requestedPath.toAbsolutePath());
                return Response.status(Response.Status.BAD_REQUEST).entity("Path is not a file.").build();
            }
            if (!Files.isReadable(requestedPath)) {
                System.err.println("ERROR: File is not readable due to permissions: " + requestedPath.toAbsolutePath());
                return Response.status(Response.Status.FORBIDDEN).entity("File not readable due to permissions.").build();
            }

            // 5. Read file content using UTF-8 encoding.
            // This uses Files.readString (Java 11+). If you're on Java 8, use the commented line below.
            String content = Files.readString(requestedPath, StandardCharsets.UTF_8);
            // For Java 8: String content = new String(Files.readAllBytes(requestedPath), StandardCharsets.UTF_8);


            System.out.println("DEBUG: Successfully read content for: " + relativeFilePath);
            return Response.ok(content).build();

        } catch (IOException e) {
            System.err.println("ERROR: IOException during file content retrieval for path: " + relativeFilePath + ". Message: " + e.getMessage());
            e.printStackTrace(); // Print stack trace to your server logs for debugging
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR).entity("Server error reading file: " + e.getMessage()).build();
        } catch (SecurityException e) {
            System.err.println("SECURITY ERROR: Access denied due to SecurityManager policies for path: " + relativeFilePath + ". Message: " + e.getMessage());
            e.printStackTrace();
            return Response.status(Response.Status.FORBIDDEN).entity("Security error accessing file.").build();
        }
    }
    
    @POST
    @Path("submit")
    @Consumes(MediaType.TEXT_PLAIN) // Expecting plain text
    @Produces(MediaType.APPLICATION_JSON)
    public Response submitCode(InputStream requestBody) {
        try {
            String code = convertStreamToString(requestBody);
            File targetFile = new File(TARGET_FILE_PATH);
            writeFileContent(targetFile, code);
            BuildResult buildResult = runMavenBuild();
            return Response.ok(buildResult).build();
        } catch (IOException | InterruptedException e) {
            e.printStackTrace();
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR).entity(new BuildResult(false, "Error during code submission or build")).build();
        }
    }

    private String convertStreamToString(InputStream inputStream) throws IOException {
        StringBuilder stringBuilder = new StringBuilder();
        String line;
        try (java.io.BufferedReader bufferedReader = new java.io.BufferedReader(new java.io.InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            while ((line = bufferedReader.readLine()) != null) {
                stringBuilder.append(line).append("\n");
            }
        }
        return stringBuilder.toString();
    }

    private void writeFileContent(File file, String content) throws IOException {
        // Ensure the parent directory exists
        if (!file.getParentFile().exists()) {
            file.getParentFile().mkdirs();
        }
        try (FileWriter writer = new FileWriter(file)) {
            writer.write(content);
        }
    }

    private BuildResult runMavenBuild() throws IOException, InterruptedException {
        File projectDir = new File(LAMBDA_WARMER_PROJECT_DIR);
        System.out.println("System PATH: " + System.getenv("PATH"));
        // if local
        //ProcessBuilder processBuilder = new ProcessBuilder("C:\\Users\\adamm\\apache-maven-3.9.9-bin\\apache-maven-3.9.9\\bin\\mvn.cmd", "clean", "test");
        
        // if host
        ProcessBuilder processBuilder = new ProcessBuilder("/usr/share/maven/bin/mvn", "clean", "test");
        processBuilder.directory(projectDir);
        Process process = processBuilder.start();

        StringBuilder output = new StringBuilder();
        java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(process.getInputStream()));
        String line;
        while ((line = reader.readLine()) != null) {
            System.out.println(line);
            output.append(line).append("\n");
        }

        boolean buildSuccessful = process.waitFor(10, TimeUnit.MINUTES); // Wait up to 10 minutes

        return new BuildResult(buildSuccessful, output.toString());
    }

    // Helper class for build result
    private static class BuildResult {
        public boolean buildSuccessful;
        public String buildOutput;

        public BuildResult(boolean buildSuccessful, String buildOutput) {
            this.buildSuccessful = buildSuccessful;
            this.buildOutput = buildOutput;
        }
    }    
}