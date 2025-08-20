package com.example.lambda;

import java.util.Map;

public interface LambdaManager {

    /**
     * Gets the current number of warm instances for a given lambda function.
     *
     * @param functionName The name of the lambda function.
     * @return The number of warm instances, or 0 if the function is not managed.
     */
    int getWarmCount(String functionName);

    /**
     * Simulates a request for a lambda function, updating its last request time.
     *
     * @param functionName The name of the requested lambda function.
     */
    void request(String functionName);

    /**
     * Manages the warm instances, potentially undeploying idle ones based on the keep-alive duration.
     */
    void manage();
}