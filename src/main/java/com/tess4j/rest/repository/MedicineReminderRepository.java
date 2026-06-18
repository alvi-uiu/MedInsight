/* (C) 2024 */
package com.tess4j.rest.repository;

import com.tess4j.rest.model.MedicineReminder;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MedicineReminderRepository extends JpaRepository<MedicineReminder, Long> {

  List<MedicineReminder> findByUserId(Long userId);

  List<MedicineReminder> findByIsActiveTrue();
}
