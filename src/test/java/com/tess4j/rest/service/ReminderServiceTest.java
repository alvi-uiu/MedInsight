/* (C) 2024 */
package com.tess4j.rest.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.tess4j.rest.model.MedicineReminder;
import com.tess4j.rest.model.ReminderNotification;
import com.tess4j.rest.repository.MedicineReminderRepository;
import com.tess4j.rest.repository.ReminderNotificationRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class ReminderServiceTest {

  @Mock private MedicineReminderRepository reminderRepository;
  @Mock private ReminderNotificationRepository notificationRepository;

  @InjectMocks private ReminderService reminderService;

  @Test
  void createReminder_savesAndReturnsReminder() {
    MedicineReminder saved = new MedicineReminder();
    saved.setId(1L);
    saved.setUserId(ReminderService.USER_ID);
    saved.setMedicineName("Paracetamol");
    saved.setDosage("500mg");
    saved.setReminderTimes("08:00,20:00");
    when(reminderRepository.save(any())).thenReturn(saved);

    ReminderService.ReminderRequest request =
        new ReminderService.ReminderRequest(
            "Paracetamol", "500mg", "08:00,20:00", LocalDate.now(), null, "Take with food");

    MedicineReminder result = reminderService.createReminder(request);

    assertNotNull(result);
    assertEquals("Paracetamol", result.getMedicineName());
    assertEquals("500mg", result.getDosage());
    verify(reminderRepository).save(any());
  }

  @Test
  void getAllReminders_returnsAllReminders() {
    MedicineReminder r1 = new MedicineReminder();
    r1.setMedicineName("Paracetamol");
    MedicineReminder r2 = new MedicineReminder();
    r2.setMedicineName("Amoxicillin");
    when(reminderRepository.findByUserId(ReminderService.USER_ID)).thenReturn(List.of(r1, r2));

    List<MedicineReminder> result = reminderService.getAllReminders();

    assertEquals(2, result.size());
    assertEquals("Paracetamol", result.get(0).getMedicineName());
    assertEquals("Amoxicillin", result.get(1).getMedicineName());
  }

  @Test
  void getUnreadCount_returnsCorrectCount() {
    when(notificationRepository.countByUserIdAndIsReadFalse(ReminderService.USER_ID))
        .thenReturn(3L);

    long count = reminderService.getUnreadCount();

    assertEquals(3L, count);
  }

  @Test
  void toggleReminder_flipsActiveStateFromTrueToFalse() {
    MedicineReminder reminder = new MedicineReminder();
    reminder.setId(1L);
    reminder.setUserId(ReminderService.USER_ID);
    reminder.setMedicineName("Paracetamol");
    reminder.setActive(true);
    when(reminderRepository.findById(1L)).thenReturn(Optional.of(reminder));
    when(reminderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

    MedicineReminder result = reminderService.toggleReminder(1L);

    assertFalse(result.isActive());
    verify(reminderRepository).save(reminder);
  }

  @Test
  void toggleReminder_flipsActiveStateFromFalseToTrue() {
    MedicineReminder reminder = new MedicineReminder();
    reminder.setId(2L);
    reminder.setUserId(ReminderService.USER_ID);
    reminder.setMedicineName("Ibuprofen");
    reminder.setActive(false);
    when(reminderRepository.findById(2L)).thenReturn(Optional.of(reminder));
    when(reminderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

    MedicineReminder result = reminderService.toggleReminder(2L);

    assertTrue(result.isActive());
  }

  @Test
  void deleteReminder_callsRepositoryDelete() {
    MedicineReminder reminder = new MedicineReminder();
    reminder.setId(1L);
    reminder.setUserId(ReminderService.USER_ID);
    reminder.setMedicineName("Paracetamol");
    when(reminderRepository.findById(1L)).thenReturn(Optional.of(reminder));

    reminderService.deleteReminder(1L);

    verify(reminderRepository).delete(reminder);
  }

  @Test
  void markNotificationRead_updatesIsReadField() {
    ReminderNotification notification = new ReminderNotification();
    notification.setId(1L);
    notification.setUserId(ReminderService.USER_ID);
    notification.setRead(false);
    when(notificationRepository.findById(1L)).thenReturn(Optional.of(notification));

    reminderService.markNotificationRead(1L);

    assertTrue(notification.isRead());
    verify(notificationRepository).save(notification);
  }

  @Test
  void getNotifications_returnsNotificationsInDescendingOrder() {
    ReminderNotification n1 = new ReminderNotification();
    n1.setMedicineName("Paracetamol");
    n1.setCreatedAt(LocalDateTime.now());
    ReminderNotification n2 = new ReminderNotification();
    n2.setMedicineName("Amoxicillin");
    n2.setCreatedAt(LocalDateTime.now().minusHours(1));
    when(notificationRepository.findByUserIdOrderByCreatedAtDesc(ReminderService.USER_ID))
        .thenReturn(List.of(n1, n2));

    List<ReminderNotification> result = reminderService.getNotifications();

    assertEquals(2, result.size());
    assertEquals("Paracetamol", result.get(0).getMedicineName());
  }
}
