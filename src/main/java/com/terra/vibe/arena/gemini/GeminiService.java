package com.terra.vibe.arena.gemini; // You might want to put this in a new 'gemini' package

import com.terra.vibe.arena.pojo.ProblemMetadata;
import com.terra.vibe.arena.pojo.transport.AIReply;

import com.google.genai.Client;
import com.google.genai.types.GenerateContentResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper; // For robust JSON deserialization

import java.io.IOException;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.List;
import java.util.Map;
import java.util.Random; // For exponential backoff jitter
import java.util.concurrent.TimeUnit; // For Thread.sleep

import javax.ws.rs.core.Response;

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
    private final int maxRetries = 5;
    private final long initialDelayMs = 500;
    private final ObjectMapper objectMapper; // Jackson ObjectMapper for JSON handling
    private static Random random = new Random();
    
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
        // Construct the detailed prompt for Gemini, enforcing JSON output structure
    	String targetPaths = "";
    	for (String s : problemMetadata.targetPaths.keySet()) {
    		targetPaths += problemMetadata.targetPaths.get(s) + "\n";
    	}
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
            problemMetadata != null && problemMetadata.targetPaths != null ? "{" + targetPaths + "}" : "{}",
            userPrompt
        );

        try (Client client = new Client()) {
            for (int i = 0; i < maxRetries; i++) {
                try {
                    GenerateContentResponse response =
                            client.models.generateContent(
                                "gemini-2.5-flash", // Using gemini-2.5-flash as discussed
                                fullPrompt,
                                null);
                    String rawResponse = response.text();
                    client.close();
                    System.out.println("Raw Gemini Response: " + rawResponse); // Log the raw response
                    String jsonResponse = rawResponse.replace("```json", "").replace("```", "").trim();
                    System.out.println("Cleaned JSON Response: " + jsonResponse); // Log the cleaned response
                        
                    // Use Jackson ObjectMapper to deserialize the JSON string into AIReply POJO
                    return objectMapper.readValue(jsonResponse, AIReply.class);           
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
}
