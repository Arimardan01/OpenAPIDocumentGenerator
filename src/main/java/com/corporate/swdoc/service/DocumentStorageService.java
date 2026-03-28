package com.corporate.swdoc.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.io.*;
import java.nio.file.*;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Stores generated PDF documents on disk with auto-cleanup.
 * Exact same logic as original DocumentStorage.cs:
 * - Saves documents with GUID names
 * - Cleanup timer runs every 20 minutes
 * - Deletes documents older than 1 day
 */
@Service
public class DocumentStorageService implements IDocumentStorage {

    private static final Logger log = LoggerFactory.getLogger(DocumentStorageService.class);

    @Value("${swdoc.docs-directory}")
    private String docDirectory;

    @PostConstruct
    public void init() {
        // Same as original constructor — create docs directory if not exists
        File dir = new File(docDirectory);
        if (!dir.exists()) {
            dir.mkdirs();
        }
    }

    /**
     * Cleanup timer — runs every 20 minutes (same as original:
     * TimeSpan.FromMinutes(20)).
     * Deletes files older than 1 day (same as original: TimeSpan.FromDays(1)).
     */
    @Scheduled(fixedRate = 20 * 60 * 1000) // 20 minutes in milliseconds
    public void cleanupOldDocuments() {
        File dir = new File(docDirectory);
        File[] files = dir.listFiles();
        if (files == null)
            return;

        Instant oneDayAgo = Instant.now().minus(Duration.ofDays(1));

        for (File file : files) {
            Instant fileCreationTime = Instant.ofEpochMilli(file.lastModified());
            if (fileCreationTime.isBefore(oneDayAgo)) {
                if (file.delete()) {
                    log.info("Cleaned up old document: {}", file.getName());
                }
            }
        }
    }

    /**
     * Retrieves a stored document by ID.
     * Same as original GetDocument() — opens file from docs directory.
     */
    @Override
    public InputStream getDocument(String id) {
        try {
            return new FileInputStream(Paths.get(docDirectory, id).toString());
        } catch (FileNotFoundException e) {
            throw new RuntimeException("Document not found: " + id, e);
        }
    }

    /**
     * Saves a document and returns its unique ID.
     * Same as original SaveDocument() — generates GUID name, copies stream to file.
     */
    @Override
    public String saveDocument(InputStream document) {
        String docName = UUID.randomUUID().toString().replace("-", "");
        Path docPath = Paths.get(docDirectory, docName);

        try (OutputStream out = new FileOutputStream(docPath.toFile())) {
            document.transferTo(out);
        } catch (IOException e) {
            throw new RuntimeException("Failed to save document", e);
        }

        return docName;
    }
}
