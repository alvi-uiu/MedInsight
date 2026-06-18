/* (C) 2024 */
package com.tess4j.rest.controller;

import com.tess4j.rest.model.MedicineReminder;
import com.tess4j.rest.model.ReminderNotification;
import com.tess4j.rest.service.ReminderService;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class ReminderController {

  private final ReminderService reminderService;

  public ReminderController(ReminderService reminderService) {
    this.reminderService = reminderService;
  }

  @PostMapping("/reminders")
  public ResponseEntity<MedicineReminder> createReminder(
      @RequestBody ReminderService.ReminderRequest request) {
    return ResponseEntity.ok(reminderService.createReminder(request));
  }

  @GetMapping("/reminders")
  public ResponseEntity<List<MedicineReminder>> getReminders() {
    return ResponseEntity.ok(reminderService.getAllReminders());
  }

  @PutMapping("/reminders/{id}")
  public ResponseEntity<MedicineReminder> updateReminder(
      @PathVariable Long id, @RequestBody ReminderService.ReminderRequest request) {
    return ResponseEntity.ok(reminderService.updateReminder(id, request));
  }

  @DeleteMapping("/reminders/{id}")
  public ResponseEntity<Map<String, String>> deleteReminder(@PathVariable Long id) {
    reminderService.deleteReminder(id);
    return ResponseEntity.ok(Map.of("message", "Reminder deleted"));
  }

  @PatchMapping("/reminders/{id}/toggle")
  public ResponseEntity<MedicineReminder> toggleReminder(@PathVariable Long id) {
    return ResponseEntity.ok(reminderService.toggleReminder(id));
  }

  @GetMapping("/notifications")
  public ResponseEntity<List<ReminderNotification>> getNotifications() {
    return ResponseEntity.ok(reminderService.getNotifications());
  }

  @PatchMapping("/notifications/{id}/read")
  public ResponseEntity<Map<String, String>> markRead(@PathVariable Long id) {
    reminderService.markNotificationRead(id);
    return ResponseEntity.ok(Map.of("message", "Notification marked as read"));
  }

  @PatchMapping("/notifications/read-all")
  public ResponseEntity<Map<String, String>> markAllRead() {
    reminderService.markAllRead();
    return ResponseEntity.ok(Map.of("message", "All notifications marked as read"));
  }

  @GetMapping("/notifications/unread-count")
  public ResponseEntity<Map<String, Long>> getUnreadCount() {
    return ResponseEntity.ok(Map.of("count", reminderService.getUnreadCount()));
  }
}
