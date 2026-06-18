/* (C) 2024 */
package com.tess4j.rest.controller;

import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/calculator")
@CrossOrigin(origins = "*")
public class DosageCalculatorController {

  /**
   * Calculate total medicine requirement based on dosage pattern
   *
   * <p>Example: 1+0+1 (morning+afternoon+night) for 7 days = 2 tablets/day × 7 = 14 tablets
   */
  @PostMapping("/dosage")
  public ResponseEntity<Map<String, Object>> calculateDosage(@RequestBody DosageRequest request) {
    try {
      // Parse dosage pattern (e.g., "1+0+1" or "1-0-1")
      String pattern = request.dosagePattern().replace("-", "+").trim();
      String[] parts = pattern.split("\\+");

      if (parts.length != 3) {
        return ResponseEntity.badRequest()
            .body(
                Map.of(
                    "success",
                    false,
                    "error",
                    "Invalid dosage pattern. Use format: morning+afternoon+night (e.g., 1+0+1)"));
      }

      // Calculate daily dosage
      int morning = parseDosage(parts[0]);
      int afternoon = parseDosage(parts[1]);
      int night = parseDosage(parts[2]);
      int dailyTotal = morning + afternoon + night;

      // Calculate total for duration
      int totalTablets = dailyTotal * request.days();
      int totalMg = totalTablets * request.mgPerTablet();

      // Calculate estimated cost (if price per tablet provided)
      double estimatedCost = 0;
      if (request.pricePerTablet() != null && request.pricePerTablet() > 0) {
        estimatedCost = totalTablets * request.pricePerTablet();
      }

      return ResponseEntity.ok(
          Map.of(
              "success", true,
              "medicine", request.medicineName(),
              "dosagePattern",
                  Map.of(
                      "morning", morning,
                      "afternoon", afternoon,
                      "night", night,
                      "dailyTotal", dailyTotal),
              "duration",
                  Map.of(
                      "days", request.days(),
                      "totalTablets", totalTablets,
                      "totalMg", totalMg),
              "schedule", generateSchedule(morning, afternoon, night, request.days()),
              "estimatedCost",
                  estimatedCost > 0 ? String.format("%.2f", estimatedCost) : "Not provided"));

    } catch (Exception e) {
      return ResponseEntity.badRequest()
          .body(Map.of("success", false, "error", "Calculation error: " + e.getMessage()));
    }
  }

  /** Extract dosage pattern from prescription text */
  @PostMapping("/extract")
  public ResponseEntity<Map<String, Object>> extractDosageFromText(
      @RequestBody Map<String, String> request) {
    String text = request.get("text");
    if (text == null || text.isEmpty()) {
      return ResponseEntity.badRequest()
          .body(Map.of("success", false, "error", "No text provided"));
    }

    // Pattern to match dosage like "1+0+1", "0+0+1", "1-1-1", etc.
    java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("(\\d+[+-]\\d+[+-]\\d+)");
    java.util.regex.Matcher matcher = pattern.matcher(text);

    java.util.List<Map<String, Object>> dosages = new java.util.ArrayList<>();
    while (matcher.find()) {
      String dosageStr = matcher.group(1).replace("-", "+");
      String[] parts = dosageStr.split("\\+");

      int morning = Integer.parseInt(parts[0].trim());
      int afternoon = Integer.parseInt(parts[1].trim());
      int night = Integer.parseInt(parts[2].trim());
      int dailyTotal = morning + afternoon + night;

      dosages.add(
          Map.of(
              "pattern", matcher.group(1),
              "morning", morning,
              "afternoon", afternoon,
              "night", night,
              "dailyTotal", dailyTotal));
    }

    return ResponseEntity.ok(
        Map.of("success", true, "dosagesFound", dosages.size(), "dosages", dosages));
  }

  private int parseDosage(String value) {
    try {
      return Integer.parseInt(value.trim());
    } catch (NumberFormatException e) {
      return 0;
    }
  }

  private java.util.List<Map<String, Object>> generateSchedule(
      int morning, int afternoon, int night, int days) {
    java.util.List<Map<String, Object>> schedule = new java.util.ArrayList<>();

    String[] timeSlots = {"06:00", "13:00", "20:00"}; // Morning, Afternoon, Night
    String[] labels = {"Morning", "Afternoon", "Night"};
    int[] dosages = {morning, afternoon, night};

    for (int day = 1; day <= Math.min(days, 7); day++) { // Show first week
      java.util.List<Map<String, String>> daySchedule = new java.util.ArrayList<>();

      for (int i = 0; i < 3; i++) {
        if (dosages[i] > 0) {
          daySchedule.add(
              Map.of(
                  "time", timeSlots[i],
                  "label", labels[i],
                  "tablets", String.valueOf(dosages[i])));
        }
      }

      schedule.add(
          Map.of(
              "day", day,
              "slots", daySchedule));
    }

    return schedule;
  }

  public record DosageRequest(
      String medicineName,
      String dosagePattern, // e.g., "1+0+1"
      int mgPerTablet,
      int days,
      Double pricePerTablet // optional
      ) {}
}
