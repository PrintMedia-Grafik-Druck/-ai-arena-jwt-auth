package com.example.vibecoder;

import javax.ws.rs.ApplicationPath;
import javax.ws.rs.core.Application;

@ApplicationPath("/api")
public class VibeCoderApplication extends Application {
    // Jersey will automatically discover your resource classes
    // in the com.example.vibecoder package.
}