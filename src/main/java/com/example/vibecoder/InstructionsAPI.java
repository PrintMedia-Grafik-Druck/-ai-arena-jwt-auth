package com.example.vibecoder;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;

@Path("instructions")
public class InstructionsAPI {

    @GET
    @Produces(MediaType.TEXT_PLAIN)
    public String getInstructions() {
        return ins;
    }
    
    private static String ins = "\"Your task is to prompt Gemini to generate Java code for a class that keeps lambdas warm.\r\n\r\n"
    		+ "Please generate a Java class named LambdaWarmUpManager that takes a LambdaWarmUpConfig object in its constructor. This manager should maintain the desired number of warm instances for each lambda function specified in the configuration.\r\n"
    		+ "\r\n"
    		+ "The LambdaWarmUpManager should have the following methods:\r\n"
    		+ "\r\n"
    		+ "getWarmCount(String functionName): Returns the current number of warm instances for the given lambda function.\r\n"
    		+ "request(String functionName): Simulates a request for a lambda function. This method should update the internal state of the manager to track recent requests. For this POC, you don't need to implement any actual lambda invocation.\r\n"
    		+ "manage(): This method should be called periodically (e.g., by a timer). It should check the last request times for each lambda function and decide if any warm instances should be \"undeployed\" (simulated). If a warm instance hasn't been requested within the keepAliveDuration specified in the LambdaWarmUpConfig, it should be considered for undeployment. For this POC, you don't need to actually undeploy anything; simply update the internal tracking of warm counts.\r\n"
    		+ "For the LambdaWarmUpConfig, assume it will contain:\r\n"
    		+ "\r\n"
    		+ "lambdaCounts: A map where the key is the lambda function name (String) and the value is the desired number of warm instances (Integer).\r\n"
    		+ "averageWarmCompletionTime: A map where the key is the lambda function name (String) and the value is the average time it takes for a warm invocation to complete (Long, in milliseconds). This isn't directly used in this simplified manager but might be relevant in a more complex implementation.\r\n"
    		+ "coldStartTime: A map where the key is the lambda function name (String) and the value is the time it takes for a cold start (Long, in milliseconds). This isn't directly used in this simplified manager but might be relevant in a more complex implementation.\r\n"
    		+ "keepAliveDuration: A Long representing how long warm instances should be kept alive (in milliseconds) before potentially being allowed to become cold.\r\n"
    		+ "Your LambdaWarmUpManager should:\r\n"
    		+ "\r\n"
    		+ "Initialize its internal tracking of warm lambda counts based on the lambdaCounts from the LambdaWarmUpConfig provided in the constructor.\r\n"
    		+ "Update the last request time for a lambda function when the request() method is called.\r\n"
    		+ "In the manage() method, simulate undeploying warm instances that haven't been requested within the keepAliveDuration by decrementing the internal warm count (but not going below zero)."
    		;
}