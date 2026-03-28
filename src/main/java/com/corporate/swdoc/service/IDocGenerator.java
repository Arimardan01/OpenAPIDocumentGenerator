package com.corporate.swdoc.service;

import com.corporate.swdoc.model.AsciiFont;
import java.io.InputStream;

/**
 * Interface for document generation.
 * Same as original IDocGenerator.cs
 */
public interface IDocGenerator {
    InputStream convertJsonToPdf(String data, boolean openApi, AsciiFont font);
}
