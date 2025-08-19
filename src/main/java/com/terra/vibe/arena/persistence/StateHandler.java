package com.terra.vibe.arena.persistence;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

public class StateHandler {

	ObjectMapper objectMapper;
	String basePath;
	
    StateHandler(String basePath) {
    	this.basePath = basePath;
    	objectMapper = new ObjectMapper();
        objectMapper.setSerializationInclusion(Include.NON_NULL);
        objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
    }

    // Helper Methods
    <T> T readPojo(String filePath, Class<T> valueType) throws IOException {
        //System.out.println("Reading: " + UrlProvider.getBasePath() + " / " + userId + " / " + filePath);
        Path path = Paths.get(basePath, filePath);
        Files.createDirectories(path.getParent()); // Create parent directories if they don't exist
        if (Files.exists(path)) {
            return objectMapper.readValue(path.toFile(), valueType);
        }
        return null;
    }

    void writePojo(String filePath, Object object) throws IOException {
        //System.out.println("Writing: " + UrlProvider.getBasePath() + " / " + userId + " / " + filePath);
        Path path = Paths.get(basePath, filePath);
        Files.createDirectories(path.getParent());
        objectMapper.writeValue(path.toFile(), object);
    }

    void deleteFile(String filePath) throws IOException {
        Path path = Paths.get(basePath, filePath);
        if (Files.exists(path)) {
            Files.delete(path);
        }
    }

    <T> T readPojo(String filePath, TypeReference<T> typeReference) throws IOException {
        //System.out.println("Reading: " + UrlProvider.getBasePath() + " / " + userId + " / " + filePath);
        Path path = Paths.get(basePath, filePath);
        Files.createDirectories(path.getParent()); // Create parent directories if they don't exist
        if (Files.exists(path)) {
            return objectMapper.readValue(path.toFile(), typeReference);
        }
        return null;
    }
    
    boolean exists(String filePath) throws IOException {
        Path path = Paths.get(basePath, filePath);
        Files.createDirectories(path.getParent()); // Create parent directories if they don't exist
        return Files.exists(path);
    }
}
