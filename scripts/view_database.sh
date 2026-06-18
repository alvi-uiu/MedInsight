#!/bin/bash

echo "=========================================="
echo "    MedInsight Database Viewer"
echo "=========================================="
echo ""

# Check if PostgreSQL is running
echo "1. Checking PostgreSQL status..."
sudo service postgresql status | grep -q "active" && echo "   ✅ PostgreSQL is running" || echo "   ❌ PostgreSQL is not running"
echo ""

# List all tables
echo "2. Database Tables:"
echo "   -----------------"
sudo -u postgres psql -d ocr -c "\dt" 2>/dev/null | grep -E "^\s+public"
echo ""

# Table structure
echo "3. Table Structure (images):"
echo "   --------------------------"
sudo -u postgres psql -d ocr -c "\d images" 2>/dev/null | tail -15
echo ""

# Total records count
echo "4. Total Records:"
echo "   ---------------"
COUNT=$(sudo -u postgres psql -d ocr -t -c "SELECT COUNT(*) FROM images;" 2>/dev/null | xargs)
echo "   Total prescriptions saved: $COUNT"
echo ""

if [ "$COUNT" -eq "0" ]; then
    echo "   ⚠️  No records found in database."
    echo "      Upload a prescription to see data here."
    echo ""
    exit 0
fi

# Summary of all records
echo "5. All Prescriptions Summary:"
echo "   ---------------------------"
sudo -u postgres psql -d ocr -c "
SELECT 
    id AS 'ID',
    user_id AS 'User',
    extension AS 'Type',
    LENGTH(image_data) AS 'Image Size (bytes)',
    LENGTH(extracted_text) AS 'Text Length (chars)',
    SUBSTRING(extracted_text, 1, 50) AS 'Preview'
FROM images;
" 2>/dev/null
echo ""

# Detailed view of each record
echo "6. Detailed Prescription Records:"
echo "   ==============================="
echo ""

# Get all IDs and loop through them
IDS=$(sudo -u postgres psql -d ocr -t -c "SELECT id FROM images ORDER BY id;" 2>/dev/null | xargs)

for ID in $IDS; do
    echo "   ┌────────────────────────────────────────"
    echo "   │ PRESCRIPTION #$ID"
    echo "   ├────────────────────────────────────────"
    
    # Get metadata
    sudo -u postgres psql -d ocr -c "
SELECT 
    'User ID:    ' || user_id,
    'File Type:  ' || extension,
    'Image Size: ' || LENGTH(image_data) || ' bytes',
    'Text Chars: ' || LENGTH(extracted_text)
FROM images 
WHERE id = $ID;
" 2>/dev/null | grep -E "^\s+\|"
    
    echo "   ├────────────────────────────────────────"
    echo "   │ EXTRACTED TEXT:"
    echo "   ├────────────────────────────────────────"
    
    # Get extracted text
    TEXT=$(sudo -u postgres psql -d ocr -t -c "SELECT extracted_text FROM images WHERE id = $ID;" 2>/dev/null)
    echo "$TEXT" | while IFS= read -r line; do
        echo "   │ $line"
    done
    
    echo "   └────────────────────────────────────────"
    echo ""
done

echo "=========================================="
echo "   End of Database Report"
echo "=========================================="
