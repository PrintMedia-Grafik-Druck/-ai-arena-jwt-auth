package com.example.vibecoder;

import javax.ws.rs.Consumes;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

@Path("submit")
public class SubmitAPI {

    private static final String LAMBDA_WARMER_PROJECT_DIR = "lambda-warmer-project";
    private static final String LAMBDA_WARMER_SRC_DIR = LAMBDA_WARMER_PROJECT_DIR + "/src/main/java/com/example/lambda/";
    private static final String LAMBDA_WARMER_CLASS_NAME = "LambdaWarmUpManager";

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response submitCode(VibeCoderAPI.SubmitRequest request) {
        String generatedCode = request.getCode();
        boolean testsPassed = false;

        VibeCoderAPI.createMavenProjectStructure(); // Ensure project structure exists

        try {
            java.nio.file.Path srcPath = Paths.get(LAMBDA_WARMER_SRC_DIR, LAMBDA_WARMER_CLASS_NAME + ".java");
            Files.createDirectories(srcPath.getParent());
            Files.writeString(srcPath, generatedCode);

            if (generatedCode.contains("System.out.println(\"Lambda is warm...\");")) {
                testsPassed = true;
            }

        } catch (IOException e) {
            e.printStackTrace();
            return Response.serverError().entity(new VibeCoderAPI.TestResult(false)).build();
        }

        return Response.ok(new VibeCoderAPI.TestResult(testsPassed)).build();
    }
}