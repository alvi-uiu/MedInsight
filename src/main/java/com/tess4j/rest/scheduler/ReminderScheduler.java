/* (C) 2024 */
package com.tess4j.rest.scheduler;

import com.tess4j.rest.model.MedicineReminder;
import com.tess4j.rest.model.ReminderNotification;
import com.tess4j.rest.repository.MedicineReminderRepository;
import com.tess4j.rest.repository.ReminderNotificationRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ReminderScheduler {

  private static final Logger log = LoggerFactory.getLogger(ReminderScheduler.class);
  private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

  private final MedicineReminderRepository reminderRepository;
  private final ReminderNotificationRepository notificationRepository;

  public ReminderScheduler(
      MedicineReminderRepository reminderRepository,
      ReminderNotificationRepository notificationRepository) {
    this.reminderRepository = reminderRepository;
    this.notificationRepository = notificationRepository;
  }

  @Scheduled(fixedDelay = 60000)
  public void checkReminders() {
    LocalDate today = LocalDate.now();
    LocalTime now = LocalTime.now().withSecond(0).withNano(0);
    String currentTime = now.format(TIME_FMT);

    List<MedicineReminder> activeReminders = reminderRepository.findByIsActiveTrue();
    for (MedicineReminder reminder : activeReminders) {
      if (today.isBefore(reminder.getStartDate())) continue;
      if (reminder.getEndDate() != null && today.isAfter(reminder.getEndDate())) continue;

      for (String rawTime : reminder.getReminderTimes().split(",")) {
        if (!rawTime.trim().equals(currentTime)) continue;

        LocalDateTime scheduledAt = LocalDateTime.of(today, now);
        boolean alreadyFired =
            notificationRepository.existsByReminderIdAndScheduledAtBetween(
                reminder.getId(), scheduledAt.minusSeconds(30), scheduledAt.plusSeconds(30));

        if (!alreadyFired) {
          ReminderNotification notification = new ReminderNotification();
          notification.setUserId(reminder.getUserId());
          notification.setReminderId(reminder.getId());
          notification.setMedicineName(reminder.getMedicineName());
          String msg =
              "Time to take "
                  + reminder.getMedicineName()
                  + (reminder.getDosage() != null ? " (" + reminder.getDosage() + ")" : "")
                  + " at "
                  + currentTime;
          notification.setMessage(msg);
          notification.setScheduledAt(scheduledAt);
          notification.setRead(false);
          notificationRepository.save(notification);
          log.info(
              "Reminder fired: {} for userId={}", reminder.getMedicineName(), reminder.getUserId());
        }
      }
    }
  }
}
