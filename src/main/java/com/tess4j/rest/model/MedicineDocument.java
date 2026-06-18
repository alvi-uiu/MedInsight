/* (C) 2024 */
package com.tess4j.rest.model;

public class MedicineDocument {
  private String id;
  private String brandName;
  private String genericName;
  private String dosageForm;
  private String strength;
  private String manufacturer;
  private String indication;
  private String pharmacology;
  private String dosageDescription;
  private String sideEffects;
  private String contraindications;
  private String precautions;
  private String drugClass;
  private String price;

  public String getId() {
    return id;
  }

  public void setId(String id) {
    this.id = id;
  }

  public String getBrandName() {
    return brandName;
  }

  public void setBrandName(String brandName) {
    this.brandName = brandName;
  }

  public String getGenericName() {
    return genericName;
  }

  public void setGenericName(String genericName) {
    this.genericName = genericName;
  }

  public String getDosageForm() {
    return dosageForm;
  }

  public void setDosageForm(String dosageForm) {
    this.dosageForm = dosageForm;
  }

  public String getStrength() {
    return strength;
  }

  public void setStrength(String strength) {
    this.strength = strength;
  }

  public String getManufacturer() {
    return manufacturer;
  }

  public void setManufacturer(String manufacturer) {
    this.manufacturer = manufacturer;
  }

  public String getIndication() {
    return indication;
  }

  public void setIndication(String indication) {
    this.indication = indication;
  }

  public String getPharmacology() {
    return pharmacology;
  }

  public void setPharmacology(String pharmacology) {
    this.pharmacology = pharmacology;
  }

  public String getDosageDescription() {
    return dosageDescription;
  }

  public void setDosageDescription(String dosageDescription) {
    this.dosageDescription = dosageDescription;
  }

  public String getSideEffects() {
    return sideEffects;
  }

  public void setSideEffects(String sideEffects) {
    this.sideEffects = sideEffects;
  }

  public String getContraindications() {
    return contraindications;
  }

  public void setContraindications(String contraindications) {
    this.contraindications = contraindications;
  }

  public String getPrecautions() {
    return precautions;
  }

  public void setPrecautions(String precautions) {
    this.precautions = precautions;
  }

  public String getDrugClass() {
    return drugClass;
  }

  public void setDrugClass(String drugClass) {
    this.drugClass = drugClass;
  }

  public String getPrice() {
    return price;
  }

  public void setPrice(String price) {
    this.price = price;
  }

  public String toSearchableText() {
    return String.join(
        " ",
        brandName,
        genericName,
        dosageForm,
        strength,
        indication != null ? indication : "",
        drugClass != null ? drugClass : "",
        manufacturer != null ? manufacturer : "");
  }

  public String toDetailedString() {
    StringBuilder sb = new StringBuilder();
    sb.append("Brand: ").append(brandName).append("\n");
    sb.append("Generic: ").append(genericName).append("\n");
    sb.append("Form: ").append(dosageForm).append(" | Strength: ").append(strength).append("\n");
    sb.append("Manufacturer: ")
        .append(manufacturer)
        .append(" | Price: ")
        .append(price)
        .append("\n");
    if (indication != null) sb.append("Indications: ").append(indication).append("\n");
    if (pharmacology != null) sb.append("How it works: ").append(pharmacology).append("\n");
    if (dosageDescription != null) sb.append("Dosage: ").append(dosageDescription).append("\n");
    if (sideEffects != null) sb.append("Side Effects: ").append(sideEffects).append("\n");
    if (contraindications != null)
      sb.append("Do NOT use if: ").append(contraindications).append("\n");
    if (precautions != null) sb.append("Precautions: ").append(precautions).append("\n");
    return sb.toString();
  }
}
