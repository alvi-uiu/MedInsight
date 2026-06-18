/* (C) 2024 */
package com.tess4j.rest.repository;

import com.tess4j.rest.model.Image;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ImageRepository extends JpaRepository<Image, Long> {

  List<Image> findByUserId(String userId);

  // Search by text content (medicine names, doctor names, etc.)
  @Query(
      "SELECT i FROM Image i WHERE i.userId = :userId AND LOWER(i.text) LIKE LOWER(CONCAT('%', :search, '%'))")
  List<Image> searchByText(@Param("userId") String userId, @Param("search") String search);

  // Search by category
  List<Image> findByUserIdAndCategory(String userId, String category);

  // Filter by file type
  List<Image> findByUserIdAndExtension(String userId, String extension);

  // Combined search with category
  @Query(
      "SELECT i FROM Image i WHERE i.userId = :userId AND i.category = :category AND LOWER(i.text) LIKE LOWER(CONCAT('%', :search, '%'))")
  List<Image> searchByTextAndCategory(
      @Param("userId") String userId,
      @Param("category") String category,
      @Param("search") String search);
}
