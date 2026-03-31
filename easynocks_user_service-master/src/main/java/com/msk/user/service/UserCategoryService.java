package com.msk.user.service;

import java.util.List;
import org.springframework.http.ResponseEntity;

/**
 * This is a user category service interface class.
 *
 * @author Kousik Manik
 */
public interface UserCategoryService {

  public ResponseEntity<?> createUserCategory(String categoryName);

  public ResponseEntity<?> getAllActiveCategory();

  public ResponseEntity<?> getAllDeActiveCategory();

  public ResponseEntity<?> activeOrDeActiveCategory(String categoryName, boolean active);

  public boolean categoryValidOrNot(List<Long> categoryId);

}
