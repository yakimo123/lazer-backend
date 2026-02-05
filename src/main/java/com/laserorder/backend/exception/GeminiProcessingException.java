package com.laserorder.backend.exception;

/**
 * Exception thrown when Gemini AI processing fails.
 */
public class GeminiProcessingException extends RuntimeException {
    
    public GeminiProcessingException(String message) {
        super(message);
    }
    
    public GeminiProcessingException(String message, Throwable cause) {
        super(message, cause);
    }
}
