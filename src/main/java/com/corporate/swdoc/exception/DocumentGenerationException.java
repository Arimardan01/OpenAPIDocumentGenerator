package com.corporate.swdoc.exception;

/**
 * Custom exception for document generation failures.
 * Same as original DocumentGenerationException.cs
 */
public class DocumentGenerationException extends RuntimeException {

    public DocumentGenerationException(String message, Throwable cause) {
        super(message, cause);
    }
}
