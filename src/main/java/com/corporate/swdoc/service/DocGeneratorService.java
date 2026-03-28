package com.corporate.swdoc.service;

import com.corporate.swdoc.exception.DocumentGenerationException;
import com.corporate.swdoc.model.AsciiFont;
import org.asciidoctor.Asciidoctor;
import org.asciidoctor.Attributes;
import org.asciidoctor.Options;
import org.asciidoctor.SafeMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

/**
 * Core document generation service.
 *
 * Step 1: Swagger JSON → AsciiDoc (via openapi-generator-cli subprocess)
 * Step 2: Post-process AsciiDoc to fix cross-reference anchors
 * Step 3: AsciiDoc → PDF (via AsciidoctorJ)
 */
@Service
public class DocGeneratorService implements IDocGenerator {

    private static final Logger log = LoggerFactory.getLogger(DocGeneratorService.class);

    @Value("${swdoc.swagger-cli-path:swaggercli}")
    private String swaggerCliPath;

    @Value("${swdoc.temp-directory:swaggercli/temp}")
    private String tempDirectory;

    @Value("${swdoc.jvm-params:}")
    private String jvmParams;

    private String themeDirectory;
    private String fontsDirectory;

    private final Asciidoctor asciidoctor = Asciidoctor.Factory.create();

    @PostConstruct
    public void init() {
        themeDirectory = Paths.get(swaggerCliPath, "theme").toString();
        fontsDirectory = Paths.get(swaggerCliPath, "theme", "fonts").toString();

        File tempDir = new File(tempDirectory);
        if (!tempDir.exists()) {
            tempDir.mkdirs();
        }
    }

    /**
     * Converts Swagger/OpenAPI JSON to AsciiDoc using openapi-generator-cli.
     * Then post-processes the output to fix cross-reference anchors.
     */
    private String convertJsonToAscii(String data) {
        log.info("Start converting to AsciiDoc using openapi-generator-cli");
        String jsonName = UUID.randomUUID().toString().replace("-", "") + ".json";
        String asciiDirName = UUID.randomUUID().toString().replace("-", "");
        String jsonPath = Paths.get(tempDirectory, jsonName).toString();
        String asciiDirPath = Paths.get(tempDirectory, asciiDirName).toString();

        try {
            // Write JSON to temp file
            Files.writeString(Paths.get(jsonPath), data, StandardCharsets.UTF_8);

            // Run openapi-generator-cli
            runOpenApiGenerator(jsonPath, asciiDirPath);

            Path indexPath = Paths.get(asciiDirPath, "index.adoc");

            // Post-process: fix cross-reference anchors for PDF compatibility
            fixAsciiDocCrossReferences(indexPath);

            // Clean up temp JSON
            Files.deleteIfExists(Paths.get(jsonPath));

            return indexPath.toString();

        } catch (Exception e) {
            log.error("Unable to generate AsciiDoc document", e);
            throw new DocumentGenerationException("Unable to generate ascii document", e);
        }
    }

    /**
     * Post-processes the generated AsciiDoc to fix cross-reference links for PDF output.
     *
     * openapi-generator-cli creates anchors like [#UserDTO] and references like <<UserDTO>>.
     * AsciidoctorJ PDF backend needs normalized lowercase IDs with underscore prefix
     * for reliable cross-reference resolution.
     *
     * This method:
     * 1. Collects all anchor IDs ([#SomeName])
     * 2. Normalizes them to lowercase with underscore prefix ([#_somename])
     * 3. Updates all cross-references (<<SomeName>>) to match (<<_somename,SomeName>>)
     * 4. Removes toc:left (not supported in PDF backend)
     */
    private void fixAsciiDocCrossReferences(Path adocPath) throws IOException {
        String content = Files.readString(adocPath, StandardCharsets.UTF_8);

        // Collect all anchor IDs defined in the document: [#SomeName]
        Pattern anchorPattern = Pattern.compile("\\[#([A-Za-z0-9_]+)\\]");
        Matcher anchorMatcher = anchorPattern.matcher(content);
        Set<String> anchorIds = new LinkedHashSet<>();
        while (anchorMatcher.find()) {
            anchorIds.add(anchorMatcher.group(1));
        }

        // For each anchor, normalize its ID and update all cross-references
        for (String originalId : anchorIds) {
            String normalizedId = "_" + originalId.toLowerCase();

            // Replace anchor definitions: [#UserDTO] → [#_userdto]
            content = content.replace("[#" + originalId + "]", "[#" + normalizedId + "]");

            // Replace cross-references: <<UserDTO>> → <<_userdto,UserDTO>>
            // This preserves the display text while fixing the anchor target
            content = content.replace("<<" + originalId + ">>", "<<" + normalizedId + "," + originalId + ">>");

            // Also handle [.fields-UserDTO] class markers
            content = content.replace("[.fields-" + originalId + "]", "[.fields-" + normalizedId + "]");
        }

        // Replace toc:left with toc (PDF backend doesn't support left toc)
        content = content.replace(":toc: left", ":toc:");

        Files.writeString(adocPath, content, StandardCharsets.UTF_8);
        log.info("Post-processed AsciiDoc cross-references: {} anchors normalized", anchorIds.size());
    }

    /**
     * Main entry point — converts Swagger/OpenAPI JSON to PDF.
     */
    @Override
    public InputStream convertJsonToPdf(String data, boolean openApi, AsciiFont font) {
        String pdfName = UUID.randomUUID().toString().replace("-", "") + ".pdf";
        String pdfPath = Paths.get(tempDirectory, pdfName).toString();

        try {
            // Step 1: Run OpenAPI Generator to create AsciiDoc + post-process
            String indexAdocPath = convertJsonToAscii(data);
            File asciiDir = new File(indexAdocPath).getParentFile();

            // Step 2: Convert AsciiDoc → PDF using AsciidoctorJ
            convertAsciiToPdf(indexAdocPath, pdfPath, font);

            // Read PDF into memory
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            try (InputStream pdfStream = new FileInputStream(pdfPath)) {
                pdfStream.transferTo(baos);
            }

            // Clean up
            log.info("Cleaning up temporary generation files...");
            Files.deleteIfExists(Paths.get(pdfPath));
            deleteDirectory(asciiDir.toPath());

            return new ByteArrayInputStream(baos.toByteArray());

        } catch (DocumentGenerationException e) {
            throw e;
        } catch (Exception e) {
            log.error("Unable to generate PDF document", e);
            throw new DocumentGenerationException("Unable to generate pdf document", e);
        }
    }

    /**
     * Executes openapi-generator-cli subprocess.
     */
    private void runOpenApiGenerator(String jsonPath, String asciiDirPath) throws Exception {
        String jar = Paths.get(swaggerCliPath, "openapi-generator-cli.jar").toString();

        List<String> command = new ArrayList<>();
        command.add("java");
        if (jvmParams != null && !jvmParams.isEmpty()) {
            command.addAll(Arrays.asList(jvmParams.split("\\s+")));
        }
        command.add("-jar");
        command.add(jar);
        command.add("generate");
        command.add("-i");
        command.add(jsonPath);
        command.add("-g");
        command.add("asciidoc");
        command.add("-o");
        command.add(asciiDirPath);
        command.add("--skip-validate-spec");

        log.info("Running openapi-generator-cli: {}", String.join(" ", command));

        ProcessBuilder pb = new ProcessBuilder(command);
        pb.redirectErrorStream(true);
        Process process = pb.start();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                log.debug("openapi-generator: {}", line);
            }
        }

        int exitCode = process.waitFor();
        if (exitCode != 0) {
            throw new RuntimeException("openapi-generator-cli exited with code: " + exitCode);
        }
    }

    /**
     * Converts AsciiDoc to PDF using AsciidoctorJ.
     * Sets baseDir to the AsciiDoc directory so cross-references resolve correctly.
     */
    private void convertAsciiToPdf(String asciiPath, String pdfPath, AsciiFont font) {
        try {
            File asciiFile = new File(asciiPath);
            org.asciidoctor.AttributesBuilder attrBuilder = Attributes.builder();

            if (font != null) {
                String themePath = Paths.get(themeDirectory, font.name() + "-theme.yml").toString();
                attrBuilder.attribute("scripts", "cjk")
                           .attribute("pdf-theme", themePath)
                           .attribute("pdf-fontsdir", fontsDirectory);
            }

            // CRITICAL: pdfFile must be absolute, otherwise AsciidoctorJ treats it
            // as relative to baseDir and fails with "target directory does not exist"
            File pdfFile = new File(pdfPath).getAbsoluteFile();
            if (pdfFile.getParentFile() != null && !pdfFile.getParentFile().exists()) {
                pdfFile.getParentFile().mkdirs();
            }

            Options options = Options.builder()
                    .backend("pdf")
                    .safe(SafeMode.UNSAFE)
                    .baseDir(asciiFile.getParentFile())
                    .toFile(pdfFile)
                    .attributes(attrBuilder.build())
                    .build();

            asciidoctor.convertFile(asciiFile, options);

        } catch (Exception e) {
            log.error("Unable to convert AsciiDoc to PDF", e);
            throw new DocumentGenerationException("Unable to generate pdf document", e);
        }
    }

    /**
     * Recursively deletes a directory.
     */
    private void deleteDirectory(Path path) throws IOException {
        if (Files.exists(path)) {
            Files.walk(path)
                    .sorted(Comparator.reverseOrder())
                    .forEach(p -> {
                        try {
                            Files.delete(p);
                        } catch (IOException e) {
                            log.warn("Failed to delete: {}", p, e);
                        }
                    });
        }
    }
}
