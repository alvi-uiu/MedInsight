/* (C) 2024 */
package com.tess4j.rest.controller;

import com.tess4j.rest.service.GroqRAGService;
import com.tess4j.rest.service.GroqRAGService.ChatResponse;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/medicine")
@CrossOrigin(origins = "*")
public class MedicineChatController {
  private static final Logger LOGGER = LoggerFactory.getLogger(MedicineChatController.class);

  @Autowired private GroqRAGService ragService;

  @PostMapping(value = "/ask", consumes = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<ChatResponse> askQuestion(@RequestBody Map<String, String> request) {
    String question = request.get("question");
    if (question == null || question.trim().isEmpty()) {
      return ResponseEntity.badRequest().body(new ChatResponse("Please provide a question", "", 0));
    }

    LOGGER.info("Medicine chat question: {}", question);
    ChatResponse response = ragService.askMedicineQuestion(question);
    return ResponseEntity.ok(response);
  }

  @GetMapping("/health")
  public ResponseEntity<Map<String, String>> health() {
    return ResponseEntity.ok(Map.of("status", "OK", "service", "medicine-chat"));
  }
}
