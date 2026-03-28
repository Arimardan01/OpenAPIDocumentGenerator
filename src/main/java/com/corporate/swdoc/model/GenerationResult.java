package com.corporate.swdoc.model;



/**
 * Response body returned after document generation.
 * Same as the anonymous object { id, error } in original C# controller.
 */
public class GenerationResult {
    private String id;
    private String error;

    public GenerationResult(String id, String error) {
        this.id = id;
        this.error = error;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }
}
