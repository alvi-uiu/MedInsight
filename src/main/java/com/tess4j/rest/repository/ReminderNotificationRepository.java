/* (C) 2024 */
package com.tess4j.rest.repository;

import com.tess4j.rest.model.ReminderNotification;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ReminderNotificationRepository extends JpaRepository<ReminderNotification, Long> {

  List<ReminderNotification> findByUserIdOrderByCreatedAtDesc(Long userId);

  long countByUserIdAndIsReadFalse(Long userId);

  boolean existsByReminderIdAndScheduledAtBetween(
      Long reminderId, LocalDateTime start, LocalDateTime end);
}
