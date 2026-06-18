/* (C) 2024 */
package com.tess4j.rest.service;

import com.tess4j.rest.model.MedicineDocument;
import jakarta.annotation.PostConstruct;
import java.io.FileReader;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class MedicineDataLoader {
  private static final Logger LOGGER = LoggerFactory.getLogger(MedicineDataLoader.class);

  private List<MedicineDocument> medicines = new ArrayList<>();
  private Map<String, MedicineDocument> brandIndex = new HashMap<>();
  private Map<String, MedicineDocument> genericIndex = new HashMap<>();

  @PostConstruct
  public void loadData() {
    try {
      LOGGER.info("Loading medicine data from CSV files...");

      // Load generic data first (descriptions)
      Map<String, GenericInfo> genericMap = loadGenericData();

      // Load medicine data and merge with generic info
      loadMedicineData(genericMap);

      LOGGER.info("Loaded {} medicines into memory", medicines.size());
    } catch (Exception e) {
      LOGGER.error("Failed to load medicine data", e);
    }
  }

  private Map<String, GenericInfo> loadGenericData() throws Exception {
    Map<String, GenericInfo> genericMap = new HashMap<>();

    String genericPath = "data/ALL Medicine/generic.csv";
    try (Reader reader = new FileReader(genericPath);
        CSVParser csvParser =
            new CSVParser(
                reader,
                CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build())) {

      for (CSVRecord record : csvParser) {
        String genericName = record.get("generic name");
        if (genericName == null || genericName.isEmpty()) continue;

        GenericInfo info = new GenericInfo();
        info.name = genericName;
        info.indication = cleanHtml(record.get("indication description"));
        info.pharmacology = cleanHtml(record.get("pharmacology description"));
        info.dosage = cleanHtml(record.get("dosage description"));
        info.sideEffects = cleanHtml(record.get("side effects description"));
        info.contraindications = cleanHtml(record.get("contraindications description"));
        info.precautions = cleanHtml(record.get("precautions description"));
        info.drugClass = record.get("drug class");

        genericMap.put(genericName.toLowerCase(), info);
      }
    }

    LOGGER.info("Loaded {} generic entries", genericMap.size());
    return genericMap;
  }

  private void loadMedicineData(Map<String, GenericInfo> genericMap) throws Exception {
    String medicinePath = "data/ALL Medicine/medicine.csv";

    try (Reader reader = new FileReader(medicinePath);
        CSVParser csvParser =
            new CSVParser(
                reader,
                CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build())) {

      int count = 0;
      for (CSVRecord record : csvParser) {
        MedicineDocument doc = new MedicineDocument();
        doc.setId(record.get("brand id"));
        doc.setBrandName(record.get("brand name"));
        doc.setDosageForm(record.get("dosage form"));
        doc.setGenericName(record.get("generic"));
        doc.setStrength(record.get("strength"));
        doc.setManufacturer(record.get("manufacturer"));
        doc.setPrice(record.get("package container"));

        // Enrich with generic data
        if (doc.getGenericName() != null) {
          GenericInfo info = genericMap.get(doc.getGenericName().toLowerCase());
          if (info != null) {
            doc.setIndication(info.indication);
            doc.setPharmacology(info.pharmacology);
            doc.setDosageDescription(info.dosage);
            doc.setSideEffects(info.sideEffects);
            doc.setContraindications(info.contraindications);
            doc.setPrecautions(info.precautions);
            doc.setDrugClass(info.drugClass);
          }
        }

        medicines.add(doc);
        if (doc.getBrandName() != null) {
          brandIndex.put(doc.getBrandName().toLowerCase(), doc);
        }
        if (doc.getGenericName() != null) {
          genericIndex.put(doc.getGenericName().toLowerCase(), doc);
        }

        count++;
        if (count % 5000 == 0) {
          LOGGER.info("Processed {} medicines...", count);
        }
      }
    }
  }

  private String cleanHtml(String html) {
    if (html == null) return null;
    // Simple HTML tag removal
    return html.replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim();
  }

  public List<MedicineDocument> searchMedicines(String query) {
    String lowerQuery = query.toLowerCase();
    List<MedicineDocument> results = new ArrayList<>();

    // Direct brand match
    MedicineDocument brandMatch = brandIndex.get(lowerQuery);
    if (brandMatch != null) {
      results.add(brandMatch);
    }

    // Direct generic match
    MedicineDocument genericMatch = genericIndex.get(lowerQuery);
    if (genericMatch != null && !results.contains(genericMatch)) {
      results.add(genericMatch);
    }

    // Keyword search in all medicines
    for (MedicineDocument doc : medicines) {
      if (results.contains(doc)) continue;

      String searchable = doc.toSearchableText().toLowerCase();
      if (searchable.contains(lowerQuery)) {
        results.add(doc);
        if (results.size() >= 10) break; // Limit to top 10
      }
    }

    return results;
  }

  public MedicineDocument findByBrand(String brandName) {
    return brandIndex.get(brandName.toLowerCase());
  }

  public List<MedicineDocument> getAllMedicines() {
    return medicines;
  }

  private static class GenericInfo {
    String name;
    String indication;
    String pharmacology;
    String dosage;
    String sideEffects;
    String contraindications;
    String precautions;
    String drugClass;
  }
}
