# MedInsight - Prescription OCR & Medicine Intelligence System

## Project Overview

MedInsight is a comprehensive medical prescription management system that combines **OCR (Optical Character Recognition)** technology with **AI-powered medicine intelligence** to help users extract, store, and query prescription information.

### Key Features
- **Prescription Upload**: Support for PDF, PNG, JPG files
- **OCR Extraction**: Extract text from prescription images using Tesseract
- **Medicine Detection**: Automatically identify medicines from extracted text
- **AI Chat**: Ask questions about detected medicines using RAG (Retrieval-Augmented Generation)
- **History**: Store and retrieve all prescriptions in PostgreSQL database
- **Dark/Light Mode**: Glassmorphism UI with theme switching

---

## System Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                         USER LAYER                              │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐         │
│  │  Upload Page │  │  Chat Page   │  │ History Page │         │
│  │  (index.html)│  │ (chat.html)  │  │(history.html)│         │
│  └──────┬───────┘  └──────┬───────┘  └──────┬───────┘         │
└─────────┼─────────────────┼─────────────────┼───────────────────┘
          │                 │                 │
          └─────────────────┴─────────────────┘
                            │
┌───────────────────────────▼───────────────────────────────────┐
│                      FRONTEND LAYER                            │
│  • Glassmorphism UI (CSS3 + JavaScript)                        │
│  • Drag & Drop File Upload                                    │
│  • Medicine Tag Generation                                    │
│  • Real-time Chat Interface                                   │
└───────────────────────────┬───────────────────────────────────┘
                            │
┌───────────────────────────▼───────────────────────────────────┐
│                       API LAYER (Spring Boot)                 │
│  ┌─────────────────────────────────────────────────────────┐ │
│  │  OCR Endpoints                                          │ │
│  │  • POST /ocr/v1/convert      - Image to text           │ │
│  │  • POST /ocr/v1/convert-pdf  - PDF to text            │ │
│  │  • POST /ocr/v1/upload       - Save to database        │ │
│  │  • POST /ocr/v1/upload-pdf   - PDF + Save              │ │
│  │  • GET  /ocr/v1/images/users/{id} - Get history      │ │
│  └─────────────────────────────────────────────────────────┘ │
│  ┌─────────────────────────────────────────────────────────┐ │
│  │  Medicine Chat Endpoints                                │ │
│  │  • POST /api/medicine/ask    - Ask questions           │ │
│  │  • GET  /api/medicine/health - Health check            │ │
│  └─────────────────────────────────────────────────────────┘ │
└───────────────────────────┬───────────────────────────────────┘
                            │
┌───────────────────────────▼───────────────────────────────────┐
│                      SERVICE LAYER                            │
│  ┌─────────────────┐  ┌─────────────────┐  ┌────────────────┐ │
│  │ MedicineDataLoader│ │ GroqRAGService │  │ OCR Service    │ │
│  │ (CSV Parser)     │  │ (AI Chat)      │  │ (Tesseract)    │ │
│  └─────────────────┘  └─────────────────┘  └────────────────┘ │
└───────────────────────────┬───────────────────────────────────┘
                            │
┌───────────────────────────▼───────────────────────────────────┐
│                      DATA LAYER                               │
│  ┌─────────────────┐  ┌─────────────────────────────────────┐  │
│  │  PostgreSQL     │  │  ALL Medicine CSV Database        │  │
│  │  • images table │  │  • 22,000+ medicines              │  │
│  │  • id, user_id  │  │  • Generic info                   │  │
│  │  • image_data   │  │  • Indications                    │  │
│  │  • extracted_text│ │  • Side effects                   │  │
│  │  • extension    │  │  • Dosage info                    │  │
│  └─────────────────┘  └─────────────────────────────────────┘  │
└───────────────────────────────────────────────────────────────┘
                            │
┌───────────────────────────▼───────────────────────────────────┐
│                   EXTERNAL SERVICES                           │
│  ┌─────────────────┐  ┌─────────────────────────────────────┐  │
│  │  Groq API       │  │  Tesseract OCR                    │  │
│  │  (LLM: Llama    │  │  (Command-line tool)              │  │
│  │   3.3 70B)      │  │  • PDF to image conversion        │  │
│  │  • RAG queries  │  │  • Text extraction                │  │
│  │  • Medicine QA  │  │  • Bengali/English support        │  │
│  └─────────────────┘  └─────────────────────────────────────┘  │
└───────────────────────────────────────────────────────────────┘
```

---

## Component Details

### 1. Frontend Layer

#### index.html (Upload & OCR Page)
**Purpose**: Main entry point for prescription upload and OCR processing

**Key Sections**:
- **Top Navigation**: Logo, Upload/Chat/History links, Theme toggle
- **Upload Area**: Drag & drop zone with cloud upload icon (SVG)
- **Preview Section**: Shows image preview (hidden by default, displays when image loaded)
- **Success Indicator**: Green checkmark with "Upload Successful" message
- **Results Card** (Right Panel):
  - Detected medicines as clickable green tags
  - Extracted text panel
  - Quick chat questions (Side effects, Interactions, Dosage, Usage)
  - "Open Full Medicine Chat" button

**JavaScript Functions**:
- `handleFileSelect()`: Handles file selection and preview
- `processFile()`: Calls OCR API and displays results
- `extractMedicines()`: Regex-based medicine extraction from OCR text
- `showDetectedMedicines()`: Renders medicine tags
- `askAboutPrescription()`: Passes context to chat page

#### chat.html (Medicine Chat)
**Purpose**: AI-powered medicine Q&A interface

**Features**:
- Welcome message with example questions
- Chat message bubbles (user = blue, bot = gray)
- Typing indicator animation
- Formatted responses (markdown to HTML conversion)
- URL parameter support for pre-filled questions from main page

#### history.html (Prescription History)
**Purpose**: View all saved prescriptions

**Features**:
- List of all prescriptions with metadata
- Click to view full extracted text in modal
- Fetches from `/ocr/v1/images/users/{userId}`

---

### 2. Backend Layer (Spring Boot)

#### Main Application: Tess4jV1.java
**Location**: `src/main/java/com/tess4j/rest/Tess4jV1.java`

**Endpoints**:

##### OCR Endpoints
1. **POST /ocr/v1/convert**
   - Input: JSON with base64 image + extension
   - Output: Extracted text
   - Process: Decode base64 → Temp file → Tesseract CLI → Return text

2. **POST /ocr/v1/convert-pdf**
   - Input: Multipart PDF file
   - Output: Extracted text
   - Process: Save PDF → pdftoppm convert to PNG → Tesseract OCR → Return text

3. **POST /ocr/v1/upload**
   - Input: JSON with base64 image + extension + userId
   - Output: Status "success"
   - Process: Decode → Tesseract OCR → Save to PostgreSQL (image + text)

4. **POST /ocr/v1/upload-pdf**
   - Input: Multipart PDF + userId
   - Output: Status "success"
   - Process: PDF → PNG → OCR → Save to database

5. **GET /ocr/v1/images/users/{userId}**
   - Output: List of user's prescriptions
   - Process: Query PostgreSQL by userId

##### Medicine Chat Endpoints
6. **POST /api/medicine/ask**
   - Input: JSON with question
   - Output: Answer + citations + sources count
   - Process: Search medicines → Build context → Call Groq API → Return response

7. **GET /api/medicine/health**
   - Health check endpoint

---

### 3. Service Layer

#### MedicineDataLoader.java
**Purpose**: Load and index medicine data from CSV files

**Process**:
1. Load `generic.csv` (19,500+ generic drug monographs)
2. Load `medicine.csv` (22,000+ branded medicines)
3. Merge data by generic name
4. Build searchable index

**Key Data Fields**:
- Brand name, Generic name
- Dosage form, Strength, Manufacturer
- Indications, Pharmacology
- Side effects, Contraindications
- Dosage description, Precautions

**Search Function**:
- Direct brand name lookup
- Direct generic name lookup
- Keyword search in full text
- Returns top 10 matches

#### GroqRAGService.java
**Purpose**: AI-powered medicine question answering

**API**: Uses Groq Cloud API with Llama 3.3 70B model

**RAG Process**:
1. User asks question
2. Search MedicineDataLoader for relevant medicines
3. Build context with medicine details
4. Send to Groq API with system prompt
5. Return formatted answer with citations

**Context Template**:
```
RELEVANT MEDICINE DATA:
[1] Medicine Name (Generic)
   Brand: X, Manufacturer: Y
   Indications: ...
   Side Effects: ...
   
USER QUESTION: {question}

Provide helpful, accurate response with citations.
```

---

### 4. OCR Processing

#### Tesseract CLI Integration
**Why CLI instead of Tess4J library?**
- Better image format support
- More reliable for PDFs and JPEGs
- Avoids Java ImageIO issues

**Process Flow**:
1. Receive image/PDF from frontend
2. If PDF: Use `pdftoppm` to convert first page to PNG
3. Save to temporary file
4. Execute: `tesseract <image> <output> -l eng`
5. Read output.txt file
6. Return extracted text
7. Clean up temp files

---

### 5. Medicine Extraction (Frontend)

#### Smart Regex Patterns
The frontend uses multiple patterns to extract medicines from OCR text:

1. **Numbered Pattern**: `^\s*\d+[.\)]\s+([A-Za-z\s-]+?)\s+(Tablet|Capsule|Syrup)...`
   - Matches: "1. Amlopin 5 mg Tablet"

2. **Dosage Pattern**: `([A-Za-z\s-]+?)\s+(Tablet|Capsule).*\d\+\d\+\d`
   - Matches: "Amlopin 5 mg Tablet 0+0+1"

3. **Generic Pattern**: List of 50+ known medicine names
   - Amlodipine, Atorvastatin, Losartan, Clopidogrel, etc.

4. **MG Pattern**: Word before "mg"
   - Filters out non-medicine words (Patient, Date, Doctor, etc.)

**Output**: Array of medicine names displayed as clickable tags

---

### 6. Database Layer (PostgreSQL)

#### Database: `ocr`
#### Table: `images`

| Column | Type | Description |
|--------|------|-------------|
| id | BIGINT (PK) | Auto-generated ID |
| user_id | VARCHAR | User identifier (default: web_user) |
| image_data | BYTEA (LOB) | Binary image/PDF data |
| extension | VARCHAR | File type (png, jpg, pdf) |
| extracted_text | TEXT | OCR result |

**JPA Entity**: `Image.java`
- Uses `@Lob` for large binary storage
- `@JsonIgnore` on image_data to exclude from API responses
- `@Transactional` for Large Object handling

**Repository**: `ImageRepository.java`
- Extends `JpaRepository<Image, Long>`
- Custom query: `findByUserId(String userId)`

---

### 7. External Data (ALL Medicine)

#### CSV Files in `/ALL Medicine/`

1. **medicine.csv** (22,000+ rows)
   - brand_id, brand_name, type, dosage_form, generic, strength, manufacturer, price

2. **generic.csv** (19,500+ rows)
   - generic_id, generic_name, indication_description, pharmacology_description, side_effects_description, etc.

3. **indication.csv** (4,000+ rows)
   - Medical conditions and diseases

4. **drug_class.csv**
   - Drug classifications

5. **manufacturer.csv**
   - Pharma companies

6. **dosage_form.csv**
   - Dosage types (Tablet, Capsule, Syrup, etc.)

---

## API Request/Response Examples

### OCR Request
```bash
curl -X POST http://localhost:8080/ocr/v1/convert \
  -H "Content-Type: application/json" \
  -d '{
    "image": "base64encodedstring...",
    "extension": "png"
  }'
```

**Response**:
```json
{
  "text": "PRESCRIPTION TEMPLATE\nPatient Name: John Doe\n1. Napa 500 mg Tablet\n..."
}
```

### Medicine Chat Request
```bash
curl -X POST http://localhost:8080/api/medicine/ask \
  -H "Content-Type: application/json" \
  -d '{"question": "Side effects of Amlopin?"}'
```

**Response**:
```json
{
  "answer": "Amlopin (Amlodipine) is a calcium channel blocker...",
  "citations": "• Amlopin (Amlodipine) - Square Pharmaceuticals Ltd.",
  "sourcesUsed": 3
}
```

### Get History Request
```bash
curl http://localhost:8080/ocr/v1/images/users/web_user
```

**Response**:
```json
[
  {
    "id": 1,
    "userId": "web_user",
    "extension": "png",
    "text": "Extracted prescription text..."
  }
]
```

---

## File Structure

```
MedInsight/
├── src/main/java/com/tess4j/rest/
│   ├── Tess4jV1.java                 # Main Spring Boot app
│   ├── controller/
│   │   └── MedicineChatController.java # Chat API endpoints
│   ├── model/
│   │   ├── Image.java                  # JPA entity
│   │   ├── MedicineDocument.java       # Medicine data model
│   │   ├── Status.java                 # API response
│   │   └── Text.java                   # OCR response
│   ├── repository/
│   │   └── ImageRepository.java        # JPA repository
│   └── service/
│       ├── MedicineDataLoader.java     # CSV loader + search
│       └── GroqRAGService.java         # AI chat service
│
├── src/main/resources/
│   ├── static/
│   │   ├── index.html                  # Upload page
│   │   ├── chat.html                   # Chat page
│   │   └── history.html                # History page
│   └── application.yml                 # PostgreSQL config
│
├── ALL Medicine/                       # Medicine database CSVs
│   ├── medicine.csv
│   ├── generic.csv
│   ├── indication.csv
│   ├── drug_class.csv
│   ├── manufacturer.csv
│   └── dosage_form.csv
│
├── build.gradle                        # Dependencies
├── view_database.sh                    # Database viewer script
└── PROJECT_DOCUMENTATION.md            # This file
```

---

## Technology Stack

| Layer | Technology |
|-------|------------|
| **Backend** | Spring Boot 3.4.1, Java |
| **Database** | PostgreSQL 16, JPA/Hibernate |
| **OCR** | Tesseract 5.x (CLI) |
| **AI/LLM** | Groq API (Llama 3.3 70B) |
| **Frontend** | HTML5, CSS3, Vanilla JS |
| **Build** | Gradle |
| **Data** | Apache Commons CSV |

---

## How to Run

### Prerequisites
```bash
# Install PostgreSQL
sudo apt install postgresql

# Install Tesseract
sudo apt install tesseract-ocr

# Install pdftoppm (for PDF conversion)
sudo apt install poppler-utils
```

### Start the Application
```bash
# 1. Start PostgreSQL
sudo service postgresql start

# 2. Build project
cd "/home/alvi/Desktop/MedInsight"
./gradlew bootJar -x test

# 3. Run application
java -jar build/libs/MedInsight-1.6.jar

# 4. Open browser
http://localhost:8080/
```

### View Database
```bash
chmod +x "/home/alvi/Desktop/MedInsight/scripts/view_database.sh"
"/home/alvi/Desktop/MedInsight/scripts/view_database.sh"
```

---

## User Workflows

### Workflow 1: Upload & Chat
1. Go to `http://localhost:8080/`
2. Drop prescription PDF/image
3. Click "Extract & Save"
4. See detected medicines as green tags
5. Click a medicine tag → Opens chat with that medicine
6. Ask questions about dosage, side effects, etc.

### Workflow 2: Direct Chat
1. Click "Chat" in navigation
2. Type question: "What is Paracetamol used for?"
3. AI searches medicine database and responds

### Workflow 3: View History
1. Click "History" in navigation
2. See all uploaded prescriptions
3. Click any prescription to view full text

### Workflow 4: Database Query
1. Run `view_database.sh`
2. See all saved prescriptions with details

---

## Key Features Explained

### 1. Medicine Detection
- Uses 4 regex patterns to extract medicines from OCR text
- Detects numbered prescriptions (1. MedicineName)
- Detects dosage patterns (0+0+1)
- Matches against 50+ known medicine names
- Filters out false positives (Patient, Date, etc.)

### 2. RAG (Retrieval-Augmented Generation)
- User asks question
- System searches medicine database for relevant drugs
- Builds context with medicine details (indications, side effects, etc.)
- Sends context + question to Groq LLM
- Returns AI-generated answer with citations

### 3. OCR Pipeline
- PDF: Convert to PNG using pdftoppm → Tesseract OCR
- Image: Direct Tesseract OCR
- Output: Clean extracted text
- Storage: Image + text saved to PostgreSQL

### 4. Glassmorphism UI
- Backdrop blur effect
- Semi-transparent backgrounds
- Gradient borders
- Smooth animations
- Dark/Light theme support

---

## Troubleshooting

### PostgreSQL connection error
```bash
sudo service postgresql status
sudo -u postgres psql -c "ALTER USER postgres WITH PASSWORD 'postgres';"
```

### Tesseract not found
```bash
sudo apt install tesseract-ocr
which tesseract
```

### Port 8080 already in use
```bash
pkill -f MedInsight
# or
java -jar build/libs/MedInsight-1.6.jar --server.port=8081
```

---

## Future Enhancements

1. **User Authentication**: Login system for multiple users
2. **Prescription Comparison**: Compare old vs new prescriptions
3. **Reminder System**: Medicine intake reminders
4. **Multi-language**: Bengali OCR support
5. **Mobile App**: React Native/Flutter app
6. **Report Generation**: PDF export of analysis
7. **Drug Interaction Checker**: Check for dangerous combinations
8. **Pharmacy Integration**: Find nearby pharmacies

---

## Project Summary

MedInsight combines **OCR technology** with **AI intelligence** to create a powerful prescription management system. It can:

- ✅ Extract text from any prescription (PDF/Image)
- ✅ Automatically identify all medicines
- ✅ Answer questions about medicines using AI
- ✅ Store prescriptions for future reference
- ✅ Provide professional, modern UI experience

**Built for**: Medical professionals, patients, pharmacists
**Use cases**: Prescription digitization, medicine information lookup, health record keeping

---

## Author & License

**Project**: MedInsight  
**Version**: 1.6  
**Stack**: Spring Boot + PostgreSQL + Tesseract + Groq AI  
**UI**: Glassmorphism Design  
**License**: (C) 2024

---

**End of Documentation**
