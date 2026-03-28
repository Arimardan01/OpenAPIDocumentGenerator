package com.corporate.swdoc.model;

import lombok.Data;

/**
 * Request body for direct JSON spec generation.
 * Same as original SpecForm.cs
 */
public class SpecForm {
    private String text;
    private boolean openApi;
    private AsciiFont font; // nullable — same as AsciiFont? in C#

    // Getters and Setters manually defined instead of using Lombok @Data
    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public boolean isOpenApi() {
        return openApi;
    }

    public void setOpenApi(boolean openApi) {
        this.openApi = openApi;
    }

    public AsciiFont getFont() {
        return font;
    }

    public void setFont(AsciiFont font) {
        this.font = font;
    }
}
