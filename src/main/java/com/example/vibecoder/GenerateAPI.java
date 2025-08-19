package com.example.vibecoder;

import javax.ws.rs.Consumes;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

@Path("generate")
public class GenerateAPI {

    @POST
    @Consumes(MediaType.TEXT_PLAIN)
    @Produces(MediaType.TEXT_PLAIN)
    public Response generateCode(String prompt) {
        GeminiResponse geminiResponse = GeminiRetriever.getGeminiResponseData(prompt);
        if (geminiResponse != null && geminiResponse.getCandidates() != null && !geminiResponse.getCandidates().isEmpty() &&
            geminiResponse.getCandidates().get(0).getContent() != null && geminiResponse.getCandidates().get(0).getContent().getParts() != null &&
            !geminiResponse.getCandidates().get(0).getContent().getParts().isEmpty()) {
            String generatedText = geminiResponse.getCandidates().get(0).getContent().getParts().get(0).getText();
            return Response.ok(generatedText).build();
        } else {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR).entity("Failed to retrieve code from Gemini").build();
        }
    }
}