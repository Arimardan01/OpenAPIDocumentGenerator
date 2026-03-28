package com.corporate.swdoc.model;

/**
 * Request body for URL-based generation.
 * Same as original UrlForm.cs
 */
public class UrlForm {
    private String url;
    private boolean openApi;
    private AsciiFont font; // nullable — same as AsciiFont? in C#

    // Getters and Setters manually defined instead of using Lombok @Data
    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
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
