<div align="center">

# 📄 SwDoc — Swagger/OpenAPI to PDF Generator

**Transform your API specifications into beautifully formatted PDF documentation in seconds.**

[![Java](https://img.shields.io/badge/Java-17-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.5-6DB33F?style=for-the-badge&logo=spring-boot&logoColor=white)](https://spring.io/projects/spring-boot)
[![License](https://img.shields.io/badge/License-MIT-blue?style=for-the-badge)](LICENSE)

---

*Generate professional, cross-reference-aware PDF docs from any Swagger 2.0 or OpenAPI 3.x specification — via URL or direct JSON input.*

</div>

---

## ✨ Features

| Feature | Description |
|---------|-------------|
| 🔗 **URL-based Generation** | Provide a Swagger/OpenAPI URL and get a PDF instantly |
| 📝 **Spec Paste Support** | Paste raw JSON directly to generate documentation |
| 🔄 **Cross-Reference Fix** | Automatically normalizes anchor IDs for working PDF hyperlinks |
| 🎨 **Custom Font Themes** | Support for CJK and custom PDF themes via AsciidoctorJ |
| 📥 **Direct Download** | Generated PDFs are stored and downloadable via REST API |
| 🖥️ **Built-in Web UI** | Clean, static HTML frontend for easy interaction |

---

## 🏗️ Architecture

```
┌─────────────────────────────────────────────────────────┐
│                   SwDoc Application                     │
├──────────────┬──────────────────────────────────────────┤
│   Frontend   │   Static HTML UI (index.html)           │
├──────────────┼──────────────────────────────────────────┤
│  Controller  │   SwGeneratorController (REST API)      │
│              │   POST /api/sw-generator/url             │
│              │   POST /api/sw-generator/spec            │
│              │   GET  /api/sw-generator/document/{id}   │
├──────────────┼──────────────────────────────────────────┤
│   Services   │   DocGeneratorService                   │
│              │     ├─ JSON → AsciiDoc (openapi-gen CLI)│
│              │     ├─ Cross-reference post-processing  │
│              │     └─ AsciiDoc → PDF (AsciidoctorJ)    │
│              │   DocumentStorageService                 │
│              │     └─ In-memory document storage        │
├──────────────┼──────────────────────────────────────────┤
│   External   │   openapi-generator-cli 7.4.0 (JAR)    │
│              │   AsciidoctorJ 2.5.11 + PDF 2.3.9       │
└──────────────┴──────────────────────────────────────────┘
```

---

## 🚀 Quick Start

### Prerequisites

- **Java 17+** (JDK)
- **Maven 3.9+** (bundled wrapper included)

### 1. Clone the Repository

```bash
git clone https://github.com/<your-username>/SwDoc.git
cd SwDoc
```

### 2. Build the Project

```bash
# Using the Maven wrapper (recommended)
./mvnw.cmd clean package -DskipTests

# Or with system Maven
mvn clean package -DskipTests
```

> The build automatically downloads `openapi-generator-cli.jar` to the `swaggercli/` directory.

### 3. Run the Application

```bash
java -jar target/swdoc-1.0.0.jar
```

The application starts on **http://localhost:8080**.

---

## 📡 API Reference

### Generate PDF from URL

```http
POST /api/sw-generator/url
Content-Type: application/json

{
  "url": "https://petstore.swagger.io/v2/swagger.json",
  "openApi": false,
  "font": null
}
```

### Generate PDF from JSON Spec

```http
POST /api/sw-generator/spec
Content-Type: application/json

{
  "text": "{ ... swagger/openapi JSON ... }",
  "openApi": true,
  "font": null
}
```

### Download Generated PDF

```http
GET /api/sw-generator/document/{id}
```

**Response:** `application/pdf` file download (`api-documentation.pdf`)

### Response Format

```json
{
  "id": "abc123-document-id",
  "error": null
}
```

| Error Value | Meaning |
|-------------|---------|
| `null` | Success — use `id` to download |
| `WebException` | Invalid or unreachable URL |
| `GenerationError` | Failed to generate documentation |
| `UnknownException` | Unexpected server error |

---

## 🔧 Configuration

Configuration is managed via `src/main/resources/application.properties`:

```properties
# Server port
server.port=8080

# Swagger CLI paths
swdoc.swagger-cli-path=swaggercli
swdoc.temp-directory=swaggercli/temp
swdoc.docs-directory=swaggercli/docs

# Optional JVM params for openapi-generator
# swdoc.jvm-params=--add-opens java.base/java.lang=ALL-UNNAMED
```

---

## 🔗 Cross-Reference Fix

A key feature of SwDoc is the **automatic cross-reference normalization** for PDF output. The `openapi-generator-cli` produces AsciiDoc with anchors like `[#UserDTO]` and references like `<<UserDTO>>`. However, AsciidoctorJ's PDF backend normalizes IDs to lowercase with an underscore prefix during rendering, breaking these links.

SwDoc's post-processing step:

1. **Collects** all anchor IDs from the generated AsciiDoc
2. **Normalizes** them (e.g., `[#UserDTO]` → `[#_userdto]`)
3. **Updates** all cross-references to match (e.g., `<<UserDTO>>` → `<<_userdto,UserDTO>>`)
4. **Removes** unsupported PDF directives (`:toc: left` → `:toc:`)

This ensures all schema links in the generated PDF are **clickable and functional**.

---

## 📁 Project Structure

```
SwDoc/
├── src/main/java/com/corporate/swdoc/
│   ├── SwDocApplication.java            # Spring Boot entry point
│   ├── controller/
│   │   └── SwGeneratorController.java   # REST API endpoints
│   ├── service/
│   │   ├── IDocGenerator.java           # Generator interface
│   │   ├── IDocumentStorage.java        # Storage interface
│   │   ├── DocGeneratorService.java     # Core generation logic
│   │   └── DocumentStorageService.java  # In-memory doc storage
│   ├── model/
│   │   ├── UrlForm.java                 # URL request model
│   │   ├── SpecForm.java                # JSON spec request model
│   │   ├── GenerationResult.java        # API response model
│   │   └── AsciiFont.java              # Font enum
│   └── exception/
│       └── DocumentGenerationException.java
├── src/main/resources/
│   ├── application.properties           # App configuration
│   └── static/
│       └── index.html                   # Web UI
├── swaggercli/                          # OpenAPI Generator CLI
├── pom.xml                              # Maven config
└── README.md
```

---

## 🛠️ Tech Stack

| Technology | Version | Purpose |
|-----------|---------|---------|
| **Java** | 17 | Runtime |
| **Spring Boot** | 3.2.5 | Web framework |
| **AsciidoctorJ** | 2.5.11 | AsciiDoc processing |
| **AsciidoctorJ PDF** | 2.3.9 | PDF rendering |
| **OpenAPI Generator CLI** | 7.4.0 | Swagger → AsciiDoc conversion |
| **Lombok** | Latest | Boilerplate reduction |

---

## 📜 License

This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.

---

<div align="center">

**Built with ❤️ by [Arimardan Singh Parihar](https://github.com/)**

</div>
