package com.terra.vibe.arena.gemini; // You might want to put this in a new 'gemini' package

import com.terra.vibe.arena.pojo.ProblemMetadata;
import com.terra.vibe.arena.pojo.transport.AIReply;

import com.google.genai.Client;
import com.google.genai.types.GenerateContentResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper; // For robust JSON deserialization

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Random; // For exponential backoff jitter
import java.util.concurrent.TimeUnit; // For Thread.sleep

import javax.ws.rs.core.Response;

/**
 * Service class to interact with the Google Gemini AI Platform.
 * It sends prompts with structured output requirements and handles exponential backoff.
 */
public class GeminiService {

    private final int maxRetries = 5;
    private final long initialDelayMs = 500;
    private final ObjectMapper objectMapper; // Jackson ObjectMapper for JSON handling
    private static Random random = new Random();
    private static String GEMINI_API_KEY = null;
    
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
    	String targetFilenames = "";
    	if (problemMetadata != null && problemMetadata.targetPaths != null) {
    		targetFilenames = String.join(", ", problemMetadata.targetPaths.keySet());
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
            "CRITICAL: The 'artifacts' map MUST ONLY contain files from the following list: [%s]. " +
            "Do NOT generate any other files, such as 'pom.xml', '.gitignore', or build scripts. " +
            "Do NOT include any other text or formatting outside this JSON structure.\n\n" +
            "Problem Description: %s\n" +
            "User Request: %s",
            targetFilenames,
            problemMetadata != null && problemMetadata.problemStatement != null ? problemMetadata.problemStatement : "No problem statement provided.",
            userPrompt
        );

        if (GEMINI_API_KEY == null) {
        	Properties props = new Properties();
	        InputStream input = getClass().getClassLoader().getResourceAsStream("global.properties");
            if (input != null) {
                props.load(input);
                GEMINI_API_KEY = props.getProperty("apikey");
            }
        }
        
        try (Client client = Client.builder().apiKey(GEMINI_API_KEY).build()) {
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


//### Key Changes to the Prompt

//1.  **Target Files as a List:** I've changed how `targetPaths` is injected. Instead of a messy string, I've created a clean, comma-separated list of filenames. This makes the `targetPaths` list unambiguous for the model.
//2.  **Strong Negative Constraint:** I added a **"CRITICAL"** instruction that says the `artifacts` map **"MUST ONLY"** contain files from the provided list. This leaves no room for the model to add extra files.
//3.  **Explicit Exclusion:** I also added a direct, negative command: **"Do NOT generate any other files, such as 'pom.xml', '.gitignore', or build scripts."** This directly addresses the problem you're seeing.

//These changes should significantly improve the model's adherence to the file list you provide.}
}