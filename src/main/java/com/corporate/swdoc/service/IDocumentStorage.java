package com.corporate.swdoc.service;

import java.io.InputStream;

/**
 * Interface for document storage.
 * Same as original IDocumentStorage.cs
 */
public interface IDocumentStorage {
    InputStream getDocument(String id);
    String saveDocument(InputStream document);
}
