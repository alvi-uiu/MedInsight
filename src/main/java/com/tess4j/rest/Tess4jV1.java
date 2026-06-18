/* (C) 2013 */
package com.tess4j.rest;

import com.tess4j.rest.model.Image;
import com.tess4j.rest.model.Status;
import com.tess4j.rest.model.Text;
import com.tess4j.rest.repository.ImageRepository;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.net.URL;
import java.net.URLConnection;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import net.sourceforge.tess4j.TesseractException;
import org.apache.commons.codec.binary.Base64;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.bind.annotation.*;

@SpringBootApplication
@EnableScheduling
@RestController
public class Tess4jV1 {

  private Logger LOGGER = LoggerFactory.getLogger(Tess4jV1.class);

  @Autowired private ImageRepository repository;

  @RequestMapping(value = "ocr/ping", method = RequestMethod.GET)
  public Status ping() throws Exception {
    return new Status("OK");
  }

  // Feature 6: Check available OCR languages
  @GetMapping(value = "ocr/v1/languages", produces = MediaType.APPLICATION_JSON_VALUE)
  public Map<String, Object> getSupportedLanguages() {
    return Map.of(
        "languages",
            List.of(
                Map.of("code", "eng", "name", "English", "description", "Default language"),
                Map.of(
                    "code", "ben", "name", "Bengali", "description", "For Bengali prescriptions"),
                Map.of(
                    "code",
                    "eng+ben",
                    "name",
                    "English + Bengali",
                    "description",
                    "Mixed language support")),
        "default", "eng",
        "note",
            "Use 'lang' parameter in upload endpoints. Install tesseract-ocr-ben for Bengali support.");
  }

  @RequestMapping(
      value = "ocr/v1/convert",
      method = RequestMethod.POST,
      consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  public Text convertImageToText(@RequestBody final Image image) throws Exception {

    File tmpFile = File.createTempFile("ocr_image", image.getExtension());
    try {
      FileUtils.writeByteArrayToFile(tmpFile, Base64.decodeBase64(image.getImage()));
      String imageText = runTesseractCli(tmpFile);
      LOGGER.debug("OCR Image Text = " + imageText);
      return new Text(imageText);
    } catch (Exception e) {
      LOGGER.error("Exception while converting/uploading image: ", e);
      throw new TesseractException();
    } finally {
      tmpFile.delete();
    }
  }

  @RequestMapping(value = "ocr/v1/convert", method = RequestMethod.GET)
  public Text convertImageToText(
      @RequestParam String url, @RequestParam(defaultValue = "png") String extension)
      throws Exception {
    File tmpFile = File.createTempFile("ocr_image", "." + extension);
    try {
      URLConnection conn = new URL(url).openConnection();
      conn.setRequestProperty(
          "User-Agent", "Mozilla/5.0 (Windows NT 6.1; WOW64; rv:31.0) Gecko/20100101 Firefox/31.0");
      conn.connect();
      FileUtils.copyInputStreamToFile(conn.getInputStream(), tmpFile);
      // Use Tesseract CLI instead of Tess4J to avoid image format issues
      String imageText = runTesseractCli(tmpFile);
      LOGGER.debug("OCR Image Text = {}", imageText);
      return new Text(imageText);
    } catch (Exception e) {
      LOGGER.error("Exception while converting/uploading image: ", e);
      throw new TesseractException();
    } finally {
      tmpFile.delete();
    }
  }

  @RequestMapping(
      value = "ocr/v1/upload",
      method = RequestMethod.POST,
      consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  public Status doOcr(@RequestBody Image image) throws Exception {
    try {
      byte[] imageBytes = image.getImage();
      ByteArrayInputStream bis = new ByteArrayInputStream(imageBytes);
      java.awt.image.BufferedImage bufferedImage = ImageIO.read(bis);

      if (bufferedImage == null) {
        LOGGER.error(
            "ImageIO.read returned null — possibly an invalid or unsupported image format.");
        throw new IllegalArgumentException("Could not decode image from base64.");
      }

      // Save image first to get temp file for CLI
      File tmpFile = File.createTempFile("ocr_image", ".jpg");
      FileUtils.writeByteArrayToFile(tmpFile, imageBytes);
      String imageText = runTesseractCli(tmpFile);
      image.setText(imageText);
      repository.save(image);
      tmpFile.delete();
      LOGGER.debug("OCR Result = {}", imageText);
      return new Status("success");
    } catch (Exception e) {
      LOGGER.error("TesseractException while converting/uploading image: ", e);
      throw new TesseractException("OCR failed", e);
    }
  }

  @GetMapping(value = "ocr/v1/images/users/{userId}", produces = MediaType.APPLICATION_JSON_VALUE)
  @org.springframework.transaction.annotation.Transactional(readOnly = true)
  public List<Image> getUserImages(@PathVariable String userId) throws Exception {
    List<Image> userImages = new ArrayList<>();
    try {
      userImages = repository.findByUserId(userId);
    } catch (Exception e) {
      LOGGER.error("Exception occurred finding image for userId: {} ", userId, e);
      throw new Exception();
    }
    return userImages;
  }

  // Feature 2: Search prescriptions by text content
  @GetMapping(
      value = "ocr/v1/images/users/{userId}/search",
      produces = MediaType.APPLICATION_JSON_VALUE)
  @org.springframework.transaction.annotation.Transactional(readOnly = true)
  public List<Image> searchUserImages(
      @PathVariable String userId,
      @RequestParam String query,
      @RequestParam(required = false) String category)
      throws Exception {
    try {
      if (category != null && !category.isEmpty()) {
        return repository.searchByTextAndCategory(userId, category, query);
      }
      return repository.searchByText(userId, query);
    } catch (Exception e) {
      LOGGER.error("Error searching images for userId: {} ", userId, e);
      throw new Exception("Search failed", e);
    }
  }

  // Feature 2: Filter by category
  @GetMapping(
      value = "ocr/v1/images/users/{userId}/category/{category}",
      produces = MediaType.APPLICATION_JSON_VALUE)
  @org.springframework.transaction.annotation.Transactional(readOnly = true)
  public List<Image> getImagesByCategory(@PathVariable String userId, @PathVariable String category)
      throws Exception {
    try {
      return repository.findByUserIdAndCategory(userId, category);
    } catch (Exception e) {
      LOGGER.error("Error filtering by category: {} ", category, e);
      throw new Exception("Filter failed", e);
    }
  }

  // Feature 3: Export to CSV
  @GetMapping(value = "ocr/v1/images/users/{userId}/export", produces = "text/csv")
  @org.springframework.transaction.annotation.Transactional(readOnly = true)
  public String exportUserImagesToCsv(@PathVariable String userId) throws Exception {
    List<Image> images = repository.findByUserId(userId);
    StringBuilder csv = new StringBuilder();
    csv.append("ID,Category,Extension,Created At,Extracted Text Preview\n");

    for (Image img : images) {
      String textPreview =
          img.getText() != null
              ? img.getText()
                  .substring(0, Math.min(100, img.getText().length()))
                  .replace("\n", " ")
                  .replace(",", ";")
              : "";
      csv.append(
          String.format(
              "%d,%s,%s,%s,\"%s\"\n",
              img.getId(),
              img.getCategory() != null ? img.getCategory() : "Uncategorized",
              img.getExtension(),
              img.getCreatedAt() != null ? img.getCreatedAt().toString() : "N/A",
              textPreview));
    }
    return csv.toString();
  }

  private String runTesseractCli(File imageFile) throws Exception {
    return runTesseractCli(imageFile, "eng");
  }

  private String runTesseractCli(File imageFile, String language) throws Exception {
    File outputFile = File.createTempFile("ocr_", "");
    try {
      ProcessBuilder pb =
          new ProcessBuilder(
              "tesseract",
              imageFile.getAbsolutePath(),
              outputFile.getAbsolutePath(),
              "-l",
              language);
      pb.inheritIO();
      Process process = pb.start();
      int exitCode = process.waitFor();
      if (exitCode != 0) {
        throw new RuntimeException(
            "Tesseract failed with exit code: " + exitCode + " for language: " + language);
      }
      File textFile = new File(outputFile.getAbsolutePath() + ".txt");
      return FileUtils.readFileToString(textFile, "UTF-8");
    } finally {
      outputFile.delete();
      new File(outputFile.getAbsolutePath() + ".txt").delete();
    }
  }

  // Multi-language OCR endpoint supporting English + Bengali
  @PostMapping(
      value = "ocr/v1/convert-multilang",
      consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  public Text convertImageMultiLanguage(
      @RequestParam("file") org.springframework.web.multipart.MultipartFile file,
      @RequestParam(value = "lang", defaultValue = "eng+ben") String language)
      throws Exception {
    File tempFile = File.createTempFile("ocr_", ".png");
    try {
      file.transferTo(tempFile);
      String imageText = runTesseractCli(tempFile, language);
      LOGGER.debug("Multi-lang OCR Text = {}", imageText);
      return new Text(imageText);
    } catch (Exception e) {
      LOGGER.error("Exception while converting with multi-language: ", e);
      throw new TesseractException("Multi-language OCR failed", e);
    } finally {
      tempFile.delete();
    }
  }

  // Multi-language PDF OCR
  @PostMapping(
      value = "ocr/v1/convert-pdf",
      consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  public Text convertPdfToText(
      @RequestParam("file") org.springframework.web.multipart.MultipartFile file,
      @RequestParam(value = "lang", defaultValue = "eng") String language)
      throws Exception {
    File pdfFile = File.createTempFile("ocr_pdf", ".pdf");
    File pngFile = null;
    try {
      file.transferTo(pdfFile);

      // Convert PDF to PNG using pdftoppm
      pngFile = convertPdfToPng(pdfFile);

      // Run OCR on the converted image with specified language
      String imageText = runTesseractCli(pngFile, language);
      LOGGER.debug("PDF OCR Text (lang={}) = {}", language, imageText);
      return new Text(imageText);
    } catch (Exception e) {
      LOGGER.error("Exception while converting PDF: ", e);
      throw new TesseractException("PDF OCR failed", e);
    } finally {
      pdfFile.delete();
      if (pngFile != null) pngFile.delete();
    }
  }

  @PostMapping(
      value = "ocr/v1/upload-pdf",
      consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  public Status uploadPdf(
      @RequestParam("file") org.springframework.web.multipart.MultipartFile file,
      @RequestParam(value = "userId", defaultValue = "anonymous") String userId,
      @RequestParam(value = "category", required = false) String category)
      throws Exception {
    File pdfFile = File.createTempFile("ocr_pdf", ".pdf");
    File pngFile = null;
    try {
      file.transferTo(pdfFile);

      // Convert PDF to PNG
      pngFile = convertPdfToPng(pdfFile);

      // Read PNG and convert to bytes for storage
      byte[] imageBytes = FileUtils.readFileToByteArray(pngFile);

      // Run OCR
      String extractedText = runTesseractCli(pngFile);

      // Save to database
      Image image = new Image();
      image.setUserId(userId);
      image.setImage(imageBytes);
      image.setExtension("png");
      image.setText(extractedText);
      image.setCategory(category != null ? category : "General");
      repository.save(image);

      LOGGER.debug("PDF saved to DB with text length: {}", extractedText.length());
      return new Status("success");
    } catch (Exception e) {
      LOGGER.error("Exception while uploading PDF: ", e);
      throw new TesseractException("PDF upload failed", e);
    } finally {
      pdfFile.delete();
      if (pngFile != null) pngFile.delete();
    }
  }

  private File convertPdfToPng(File pdfFile) throws Exception {
    File outputBase = File.createTempFile("pdf_page", "");
    try {
      // Use pdftoppm to convert first page to PNG
      ProcessBuilder pb =
          new ProcessBuilder(
              "pdftoppm",
              "-f",
              "1",
              "-l",
              "1",
              "-png",
              pdfFile.getAbsolutePath(),
              outputBase.getAbsolutePath());
      pb.inheritIO();
      Process process = pb.start();
      int exitCode = process.waitFor();
      if (exitCode != 0) {
        throw new RuntimeException("PDF conversion failed with exit code: " + exitCode);
      }
      // pdftoppm adds -1.png suffix
      File pngFile = new File(outputBase.getAbsolutePath() + "-1.png");
      if (!pngFile.exists()) {
        throw new RuntimeException("PDF conversion output not found");
      }
      return pngFile;
    } finally {
      outputBase.delete();
    }
  }

  public static void main(String[] args) {
    SpringApplication.run(Tess4jV1.class, args);
  }
}
