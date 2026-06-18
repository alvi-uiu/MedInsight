# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build & Run

```bash
# Format code (required before build)
./gradlew spotlessApply

# Build
./gradlew build

# Run dev server
./gradlew bootRun

# Run packaged JAR
java -jar build/libs/ocr-tess4j-rest-1.6.jar
```

**Prerequisites**: Java 24+, PostgreSQL on localhost:5432, Tesseract 5.x CLI installed.

**Spotless enforced**: Build fails if code is not formatted. Always run `./gradlew spotlessApply` before `./gradlew build`.

## Architecture

**Med-Insight** is a Spring Boot 3.4.1 REST API with a static HTML5 frontend. Three main capabilities:
1. **OCR** — upload images/PDFs, extract text via Tesseract (supports Bengali + English)
2. **Medicine RAG Q&A** — natural language queries answered using a 22K-medicine CSV index + Groq LLM (Llama 3.3 70B)
3. **Dosage Calculator** — parses prescription patterns like "1+0+1" from text

### Layer Overview

| Layer | Key Files | Responsibility |
|-------|-----------|---------------|
| Controllers | `Tess4jV1`, `AuthController`, `MedicineChatController`, `DosageCalculatorController` | REST endpoints |
| Services | `GroqRAGService`, `MedicineDataLoader`, `AuthService` | Business logic |
| Repositories | `ImageRepository`, `UserRepository` | JPA queries |
| Security | `SecurityConfig`, `JwtAuthFilter`, `JwtTokenProvider` | JWT auth + BCrypt |
| Frontend | `index.html`, `chat.html`, `history.html` | Static HTML/JS (served from `resources/static/`) |

Entry point: `src/main/java/com/tess4j/rest/Tess4jV1.java`

### Medicine Q&A Data Flow

User query → `MedicineChatController` → `GroqRAGService` → searches `MedicineDataLoader` in-memory CSV index → builds context prompt → calls Groq API → returns answer.

`MedicineDataLoader` loads `medicine.csv` and `generic.csv` on startup into an in-memory list (~22K entries).

### Security Model

JWT filter guards all `/api/**` routes. Public routes: `POST /api/auth/register`, `POST /api/auth/login`. All OCR and medicine endpoints require a valid Bearer token.

## Database

PostgreSQL (`med_insight` database, default port 5432). Config in `src/main/resources/application.yml`.

- `users` — id, username, email, password (BCrypt hashed)
- `images` — id, user_id (FK), image_data (bytea), extracted_text, category, created_at

Schema is auto-managed by Hibernate (`ddl-auto`); there are no migration files.

## Critical Constraints

- **API key**: Groq API key is hardcoded in `GroqRAGService.java` — must be moved to an environment variable before any deployment.
- **CSV paths**: Medicine data paths are hardcoded to a local absolute path — parameterize via `application.yml` for portability.
- **OCR accuracy**: Tesseract achieves 5–20% accuracy on handwritten text; reliable only on clean printed prescriptions.
- **Tests disabled**: REST Assured smoke tests in `src/test/` are annotated `@Disabled` — remove the annotation to run them.
