/* (C) 2024 */
package com.tess4j.rest.service;

import com.tess4j.rest.model.MedicineReminder;
import com.tess4j.rest.model.ReminderNotification;
import com.tess4j.rest.repository.MedicineReminderRepository;
import com.tess4j.rest.repository.ReminderNotificationRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReminderService {

  // Single-user app: all reminders belong to this fixed user id.
  public static final long USER_ID = 1L;

  private final MedicineReminderRepository reminderRepository;
  private final ReminderNotificationRepository notificationRepository;

  public ReminderService(
      MedicineReminderRepository reminderRepository,
      ReminderNotificationRepository notificationRepository) {
    this.reminderRepository = reminderRepository;
    this.notificationRepository = notificationRepository;
  }

  public MedicineReminder createReminder(ReminderRequest request) {
    MedicineReminder reminder = new MedicineReminder();
    reminder.setUserId(USER_ID);
    reminder.setMedicineName(request.medicineName());
    reminder.setDosage(request.dosage());
    reminder.setReminderTimes(request.reminderTimes());
    reminder.setStartDate(request.startDate() != null ? request.startDate() : LocalDate.now());
    reminder.setEndDate(request.endDate());
    reminder.setNotes(request.notes());
    reminder.setActive(true);
    return reminderRepository.save(reminder);
  }

  public List<MedicineReminder> getAllReminders() {
    return reminderRepository.findByUserId(USER_ID);
  }

  @Transactional
  public MedicineReminder updateReminder(Long reminderId, ReminderRequest request) {
    MedicineReminder reminder =
        reminderRepository
            .findById(reminderId)
            .filter(r -> r.getUserId() == USER_ID)
            .orElseThrow(() -> new IllegalArgumentException("Reminder not found"));
    reminder.setMedicineName(request.medicineName());
    reminder.setDosage(request.dosage());
    reminder.setReminderTimes(request.reminderTimes());
    reminder.setStartDate(request.startDate());
    reminder.setEndDate(request.endDate());
    reminder.setNotes(request.notes());
    return reminderRepository.save(reminder);
  }

  public void deleteReminder(Long reminderId) {
    MedicineReminder reminder =
        reminderRepository
            .findById(reminderId)
            .filter(r -> r.getUserId() == USER_ID)
            .orElseThrow(() -> new IllegalArgumentException("Reminder not found"));
    reminderRepository.delete(reminder);
  }

  @Transactional
  public MedicineReminder toggleReminder(Long reminderId) {
    MedicineReminder reminder =
        reminderRepository
            .findById(reminderId)
            .filter(r -> r.getUserId() == USER_ID)
            .orElseThrow(() -> new IllegalArgumentException("Reminder not found"));
    reminder.setActive(!reminder.isActive());
    return reminderRepository.save(reminder);
  }

  public List<ReminderNotification> getNotifications() {
    return notificationRepository.findByUserIdOrderByCreatedAtDesc(USER_ID);
  }

  @Transactional
  public void markNotificationRead(Long notificationId) {
    notificationRepository
        .findById(notificationId)
        .filter(n -> n.getUserId() == USER_ID)
        .ifPresent(
            n -> {
              n.setRead(true);
              notificationRepository.save(n);
            });
  }

  @Transactional
  public void markAllRead() {
    notificationRepository.findByUserIdOrderByCreatedAtDesc(USER_ID).stream()
        .filter(n -> !n.isRead())
        .forEach(
            n -> {
              n.setRead(true);
              notificationRepository.save(n);
            });
  }

  public long getUnreadCount() {
    return notificationRepository.countByUserIdAndIsReadFalse(USER_ID);
  }

  public record ReminderRequest(
      String medicineName,
      String dosage,
      String reminderTimes,
      LocalDate startDate,
      LocalDate endDate,
      String notes) {}
}
