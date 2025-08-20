package com.terra.vibe.arena.gemini; // You might want to put this in a new 'gemini' package

import com.terra.vibe.arena.pojo.ProblemMetadata;
import com.terra.vibe.arena.pojo.transport.AIReply;

import com.google.cloud.aiplatform.v1beta1.EndpointName;
import com.google.cloud.aiplatform.v1beta1.PredictResponse;
import com.google.cloud.aiplatform.v1beta1.PredictionServiceClient;
import com.google.cloud.aiplatform.v1beta1.PredictionServiceSettings;
import com.google.protobuf.Value;
import com.google.protobuf.Struct;
import com.google.protobuf.util.JsonFormat;
import com.fasterxml.jackson.databind.ObjectMapper; // For robust JSON deserialization

import java.io.IOException;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.List;
import java.util.Map;
import java.util.Random; // For exponential backoff jitter
import java.util.concurrent.TimeUnit; // For Thread.sleep

/**
 * Service class to interact with the Google Gemini AI Platform.
 * It sends prompts with structured output requirements and handles exponential backoff.
 */
public class GeminiService {

    // --- Configuration Constants ---
    // !!! IMPORTANT: Replace "YOUR_GCP_PROJECT_ID" with your actual Google Cloud Project ID !!!
    private static final String PROJECT_ID = "YOUR_GCP_PROJECT_ID"; 
    private static final String LOCATION = "us-central1"; // Or your preferred region (e.g., "asia-east1")
    private static final String MODEL_ID = "gemini-2.5-flash-preview-05-20"; // Recommended Gemini Flash model

    private final ObjectMapper objectMapper; // Jackson ObjectMapper for JSON handling

    public GeminiService() {
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Generates an AI response from Gemini, formatted as an AIReply POJO.
     * The prompt instructs Gemini to return JSON with a 'text' element and 'artifacts' map.
     *
     * @param userPrompt The text prompt provided by the contestant.
     * @param problemMetadata The metadata of the current coding problem for context.
     * @return An AIReply object containing the Gemini's text response and generated code artifacts.
     * @throws IOException If there's an I/O error during the API call or JSON parsing fails after retries.
     * @throws InterruptedException If the thread is interrupted during backoff.
     */
    public AIReply generateAIReply(String userPrompt, ProblemMetadata problemMetadata) throws IOException, InterruptedException {
        PredictionServiceSettings predictionServiceSettings =
                PredictionServiceSettings.newBuilder()
                        .setEndpoint(LOCATION + "-aiplatform.googleapis.com:443")
                        .build();

        // Construct the detailed prompt for Gemini, enforcing JSON output structure
        String fullPrompt = String.format(
            "You are a helpful coding assistant for a programming contest. Your task is to generate code based on a user's request and provided problem metadata. " +
            "IMPORTANT: Your response MUST be a JSON object that maps directly to the following structure:\n" +
            "{\n" +
            "  \"text\": \"<A user-readable English explanation of the generated code or response to the user>\",\n" +
            "  \"artifacts\": {\n" +
            "    \"<filename1.ext>\": \"<code content as string>\",\n" +
            "    \"<filename2.ext>\": \"<code content as string>\",\n" +
            "    // ... other files\n" +
            "  }\n" +
            "}\n" +
            "You must provide at least one file in 'artifacts'. Ensure the file extensions are appropriate for the code (e.g., .java, .py, .js, .md). " +
            "Do NOT include any other text or formatting outside this JSON structure.\n\n" +
            "Problem Description: %s\n" +
            "Project Structure/Expected Files: %s\n" +
            "User Request: %s",
            // Safely get problem statement and target paths
            problemMetadata != null && problemMetadata.problemStatement != null ? problemMetadata.problemStatement : "No problem statement provided.",
            problemMetadata != null && problemMetadata.targetPaths != null ? JsonFormat.printer().print(convertToProtobufStruct(problemMetadata.targetPaths)) : "{}",
            userPrompt
        );

        // Prepare the instance for the prediction request
        Value.Builder instance = Value.newBuilder();
        Struct.Builder instanceStruct = Struct.newBuilder();
        instanceStruct.putFields("prompt", Value.newBuilder().setStringValue(fullPrompt).build());
        instance.setStructValue(instanceStruct.build());

        List<Value> instances = new ArrayList<>();
        instances.add(instance.build());

        // Define the response schema explicitly matching the AIReply POJO
        // This is crucial for strong type guidance for Gemini
        Struct.Builder responseSchemaBuilder = Struct.newBuilder();
        responseSchemaBuilder.putFields("text", Value.newBuilder().setStructValue(Struct.newBuilder().putFields("type", Value.newBuilder().setStringValue("STRING").build()).build()).build());
        responseSchemaBuilder.putFields("artifacts", Value.newBuilder().setStructValue(Struct.newBuilder()
                .putFields("type", Value.newBuilder().setStringValue("OBJECT").build())
                .putFields("additionalProperties", Value.newBuilder().setStructValue(Struct.newBuilder().putFields("type", Value.newBuilder().setStringValue("STRING").build()).build()).build())
                .build()).build());

        // Configure generation parameters, specifically for JSON response
        Struct.Builder generationConfigBuilder = Struct.newBuilder();
        generationConfigBuilder.putFields("responseMimeType", Value.newBuilder().setStringValue("application/json").build());
        generationConfigBuilder.putFields("responseSchema", Value.newBuilder().setStructValue(responseSchemaBuilder.build()).build());

        Value parameters = Value.newBuilder().setStructValue(generationConfigBuilder.build()).build();

        EndpointName endpoint = EndpointName.of(PROJECT_ID, LOCATION, MODEL_ID);

        int maxRetries = 5;
        long initialDelayMs = 1000; // 1 second
        Random random = new Random();

        try (PredictionServiceClient predictionServiceClient = PredictionServiceClient.create(predictionServiceSettings)) {
            for (int i = 0; i < maxRetries; i++) {
                try {
                    PredictResponse predictResponse = predictionServiceClient.predict(endpoint, instances, parameters);
                    if (!predictResponse.getPredictionsList().isEmpty()) {
                        Value prediction = predictResponse.getPredictionsList().get(0);
                        
                        // Convert Protobuf Value to JSON string
                        String jsonResponse = JsonFormat.printer().print(prediction);
                        
                        // Use Jackson ObjectMapper to deserialize the JSON string into AIReply POJO
                        return objectMapper.readValue(jsonResponse, AIReply.class);
                    }
                } catch (Exception e) {
                    if (i < maxRetries - 1) {
                        long delayMs = initialDelayMs * (1L << i) + random.nextInt(1000); // Exponential backoff with jitter
                        System.err.println("Gemini API call failed (attempt " + (i + 1) + "): " + e.getMessage() + ". Retrying in " + TimeUnit.MILLISECONDS.toSeconds(delayMs) + " seconds.");
                        TimeUnit.MILLISECONDS.sleep(delayMs); // Pause execution
                    } else {
                        throw new IOException("Failed to call Gemini API after " + maxRetries + " attempts: " + e.getMessage(), e);
                    }
                }
            }
        }
        throw new IOException("Failed to get a valid response from Gemini API after multiple retries.");
    }

    /**
     * Helper to convert a Java Map<String, String> to Google Protobuf Struct.
     * This is needed because ProblemMetadata.targetPaths is a Hashtable<String, String>.
     */
    private Struct convertToProtobufStruct(Map<String, String> stringMap) {
        Struct.Builder structBuilder = Struct.newBuilder();
        if (stringMap != null) {
            stringMap.forEach((key, val) -> structBuilder.putFields(key, Value.newBuilder().setStringValue(val).build()));
        }
        return structBuilder.build();
    }
}
