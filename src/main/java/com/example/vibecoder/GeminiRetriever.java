package com.example.vibecoder;

import com.fasterxml.jackson.databind.ObjectMapper;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

import java.io.IOException;

public class GeminiRetriever {

    public static Object readObject(String body, String url, Class _class) {
        OkHttpClient client = new OkHttpClient();
        ObjectMapper objectMapper = new ObjectMapper();
        MediaType JSON = MediaType.parse("application/json; charset=utf-8");
        RequestBody rb = RequestBody.Companion.create(body, JSON);

        Request request = new Request.Builder()
            .url(url)
            .addHeader("Content-Type", "application/json")
            .post(rb) 
            .build();
        
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("Unexpected code " + response);
            }

            String json = response.body().string();
            Object result = objectMapper.readValue(json, _class);

            System.out.println("Data Value: " + result);

            return result;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }
    
    private static String getApiKey() {
    	String geminiApiKey = System.getenv("GEMINI_API_KEY");
    	if (geminiApiKey != null) {
    	    System.out.println("GEMINI_API_KEY found: " + geminiApiKey);
    	    // Now you can use the geminiApiKey in your code.
    	} else {
    	    System.err.println("Warning: GEMINI_API_KEY environment variable not set.");
    	    // Handle the case where the environment variable is not found.
    	    // You might want to throw an exception or use a default value.
    	}
    	return geminiApiKey;
    }
    
    public static String constructGeminiUrl(String apiKey) {
    	return "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=" + apiKey;
    }

    public static String constructGeminiBody(String fullPrompt) {
    	String escapedPrompt = fullPrompt.replace("\"", "\\\"");
    	String jsonBody = String.format("{\"contents\": [{\"parts\": [{\"text\": \"%s\"}]}]}", escapedPrompt);
    	return jsonBody;
    }
    
    public final static GeminiResponse getGeminiResponseData(String prompt) {
    	GeminiResponse response = (GeminiResponse) readObject(constructGeminiBody(prompt), constructGeminiUrl(getApiKey()), 
    			GeminiResponse.class);    	
    	if (response != null) {
    	    System.out.println("Content: " + response.getCandidates().get(0).getContent());
    	    return response;
    	}
    	return null;
    }
    
    public static void main(String[] args) {
    	GeminiResponse gr = GeminiRetriever.getGeminiResponseData("Write a story about a magic backpack.");
    	System.out.println(gr.getCandidates().get(0).getContent().getParts().get(0).getText());
    }
}
