package com.corporate.swdoc.controller;

import com.corporate.swdoc.exception.DocumentGenerationException;
import com.corporate.swdoc.model.GenerationResult;
import com.corporate.swdoc.model.SpecForm;
import com.corporate.swdoc.model.UrlForm;
import com.corporate.swdoc.service.IDocGenerator;
import com.corporate.swdoc.service.IDocumentStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.stream.Collectors;

/**
 * REST controller for document generation.
 * Exact same endpoints as original SwGeneratorController.cs:
 *
 * POST /api/sw-generator/url   → Generate PDF from Swagger URL
 * POST /api/sw-generator/spec  → Generate PDF from pasted JSON
 * GET  /api/sw-generator/document/{id} → Download generated PDF
 */
@RestController
@RequestMapping("/api/sw-generator")
public class SwGeneratorController {

    private static final Logger log = LoggerFactory.getLogger(SwGeneratorController.class);

    private final IDocumentStorage storage;
    private final IDocGenerator generator;

    public SwGeneratorController(IDocumentStorage storage, IDocGenerator generator) {
        this.storage = storage;
        this.generator = generator;
    }

    /**
     * Generate PDF from a Swagger/OpenAPI URL.
     * Same as original GetDocumentByUrl() — fetches JSON from URL, generates PDF, returns { id, error }.
     */
    @PostMapping("/url")
    public ResponseEntity<GenerationResult> getDocumentByUrl(@RequestBody UrlForm data) {
        try {
            // Fetch JSON from URL (same as original WebRequest.Create + GET)
            URL url = new URL(data.getUrl());
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");

            String content;
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream()))) {
                content = reader.lines().collect(Collectors.joining("\n"));
            }

            // Generate PDF
            InputStream pdfStream = generator.convertJsonToPdf(content, data.isOpenApi(), data.getFont());

            // Save to storage and return ID
            String id = storage.saveDocument(pdfStream);
            return ResponseEntity.ok(new GenerationResult(id, null));

        } catch (java.net.MalformedURLException | java.net.UnknownHostException e) {
            // Same as original WebException handling
            return ResponseEntity.ok(new GenerationResult(null, "WebException"));

        } catch (java.io.IOException e) {
            // Network/IO errors treated same as WebException
            return ResponseEntity.ok(new GenerationResult(null, "WebException"));

        } catch (DocumentGenerationException e) {
            // Same as original DocumentGenerationException handling
            return ResponseEntity.ok(new GenerationResult(null, "GenerationError"));

        } catch (Exception e) {
            // Same as original catch-all
            log.error("Unknown exception", e);
            return ResponseEntity.ok(new GenerationResult(null, "UnknownException"));
        }
    }

    /**
     * Generate PDF from pasted JSON specification.
     * Same as original GetDocumentBySpec().
     */
    @PostMapping("/spec")
    public ResponseEntity<GenerationResult> getDocumentBySpec(@RequestBody SpecForm data) {
        try {
            // Generate PDF directly from provided JSON text
            InputStream pdfStream = generator.convertJsonToPdf(data.getText(), data.isOpenApi(), data.getFont());

            // Save to storage and return ID
            String id = storage.saveDocument(pdfStream);
            return ResponseEntity.ok(new GenerationResult(id, null));

        } catch (DocumentGenerationException e) {
            return ResponseEntity.ok(new GenerationResult(null, "GenerationError"));

        } catch (Exception e) {
            log.error("Unknown exception", e);
            return ResponseEntity.ok(new GenerationResult(null, "UnknownException"));
        }
    }

    /**
     * Download generated PDF document.
     * Same as original DownloadDocument() — returns file as "api-documentation.pdf".
     */
    @GetMapping("/document/{id}")
    public ResponseEntity<InputStreamResource> downloadDocument(@PathVariable String id) {
        InputStream stream = storage.getDocument(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=api-documentation.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(new InputStreamResource(stream));
    }
}
