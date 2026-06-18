/* (C) 2024 */
package com.tess4j.rest.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tess4j.rest.model.MedicineDocument;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

@Service
public class GroqRAGService {
  private static final Logger LOGGER = LoggerFactory.getLogger(GroqRAGService.class);

  private static final String GROQ_API_URL = "https://api.groq.com/openai/v1/chat/completions";
  private static final String MODEL = "llama-3.3-70b-versatile";

  @Autowired private MedicineDataLoader medicineLoader;

  private final WebClient webClient;
  private final ObjectMapper objectMapper;
  private final String groqApiKey;

  public GroqRAGService(
      @org.springframework.beans.factory.annotation.Value("${groq.api.key:}") String groqApiKey) {
    this.groqApiKey = groqApiKey;
    this.webClient =
        WebClient.builder()
            .baseUrl(GROQ_API_URL)
            .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + groqApiKey)
            .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
            .build();
    this.objectMapper = new ObjectMapper();
  }

  public ChatResponse askMedicineQuestion(String question) {
    // Step 1: Search for relevant medicines
    List<MedicineDocument> relevantMeds = medicineLoader.searchMedicines(question);
    LOGGER.info("Found {} relevant medicines for query: {}", relevantMeds.size(), question);

    // Step 2: Build context from retrieved medicines
    StringBuilder context = new StringBuilder();
    context.append(
        "You are a medical information assistant. Use the following medicine database to answer the user's question. "
            + "Be accurate, cite specific medicines when relevant, and include safety warnings.\n\n");
    context.append("RELEVANT MEDICINE DATA:\n");
    context.append("========================\n\n");

    for (int i = 0; i < Math.min(relevantMeds.size(), 5); i++) {
      MedicineDocument med = relevantMeds.get(i);
      context.append("[").append(i + 1).append("] ").append(med.toDetailedString()).append("\n\n");
    }

    context.append("========================\n\n");
    context.append("USER QUESTION: ").append(question).append("\n\n");
    context.append(
        "Provide a helpful, accurate response. If the context contains relevant medicines, cite them by name. "
            + "If you're unsure, say so. Always include safety warnings when appropriate.");

    // Step 3: Call Groq API
    try {
      Map<String, Object> requestBody = new HashMap<>();
      requestBody.put("model", MODEL);
      requestBody.put(
          "messages",
          new Object[] {
            Map.of("role", "system", "content", context.toString()),
            Map.of("role", "user", "content", question)
          });
      requestBody.put("temperature", 0.7);
      requestBody.put("max_tokens", 1024);

      String response =
          webClient
              .post()
              .header(HttpHeaders.AUTHORIZATION, "Bearer " + groqApiKey)
              .bodyValue(requestBody)
              .retrieve()
              .bodyToMono(String.class)
              .block();

      // Parse response
      JsonNode root = objectMapper.readTree(response);
      String answer = root.path("choices").get(0).path("message").path("content").asText();

      // Build citations
      StringBuilder citations = new StringBuilder();
      for (MedicineDocument med : relevantMeds.subList(0, Math.min(relevantMeds.size(), 3))) {
        citations.append("• ").append(med.getBrandName());
        if (med.getGenericName() != null) {
          citations.append(" (").append(med.getGenericName()).append(")");
        }
        citations.append(" - ").append(med.getManufacturer()).append("\n");
      }

      return new ChatResponse(answer, citations.toString(), relevantMeds.size());

    } catch (Exception e) {
      LOGGER.error("Error calling Groq API", e);
      return new ChatResponse(
          "Sorry, I couldn't process your question. Error: " + e.getMessage(), "", 0);
    }
  }

  public ChatResponse askWithContext(
      String question, List<MedicineDocument> contextMedicines, String prescriptionContext) {
    StringBuilder context = new StringBuilder();
    context.append(
        "You are analyzing a medical prescription. The user has asked a follow-up question about medicines in their prescription.\n\n");

    if (prescriptionContext != null) {
      context.append("PRESCRIPTION CONTEXT:\n").append(prescriptionContext).append("\n\n");
    }

    context.append("RELEVANT MEDICINE INFORMATION:\n");
    context.append("==============================\n\n");

    for (MedicineDocument med : contextMedicines) {
      context.append(med.toDetailedString()).append("\n\n");
    }

    context.append("==============================\n\n");
    context.append("USER QUESTION: ").append(question).append("\n\n");
    context.append("Answer based on the prescription context and medicine information provided.");

    try {
      Map<String, Object> requestBody = new HashMap<>();
      requestBody.put("model", MODEL);
      requestBody.put(
          "messages",
          new Object[] {
            Map.of("role", "system", "content", context.toString()),
            Map.of("role", "user", "content", question)
          });
      requestBody.put("temperature", 0.7);
      requestBody.put("max_tokens", 1024);

      String response =
          webClient
              .post()
              .header(HttpHeaders.AUTHORIZATION, "Bearer " + groqApiKey)
              .bodyValue(requestBody)
              .retrieve()
              .bodyToMono(String.class)
              .block();

      JsonNode root = objectMapper.readTree(response);
      String answer = root.path("choices").get(0).path("message").path("content").asText();

      return new ChatResponse(answer, "", contextMedicines.size());

    } catch (Exception e) {
      LOGGER.error("Error calling Groq API", e);
      return new ChatResponse(
          "Sorry, I couldn't process your question. Error: " + e.getMessage(), "", 0);
    }
  }

  public static class ChatResponse {
    private final String answer;
    private final String citations;
    private final int sourcesUsed;

    public ChatResponse(String answer, String citations, int sourcesUsed) {
      this.answer = answer;
      this.citations = citations;
      this.sourcesUsed = sourcesUsed;
    }

    public String getAnswer() {
      return answer;
    }

    public String getCitations() {
      return citations;
    }

    public int getSourcesUsed() {
      return sourcesUsed;
    }
  }
}
