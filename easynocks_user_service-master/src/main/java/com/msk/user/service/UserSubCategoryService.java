package com.msk.user.service;

import java.util.List;
import org.springframework.http.ResponseEntity;

/**
 * This is a user sub category service class.
 *
 * @author Kousik Manik
 */
public interface UserSubCategoryService {

  public ResponseEntity<?> createUserSubCategory(String subCategoryName, Long userCategoryId);

  public ResponseEntity<?> getAllActiveSubCategory(Long userCategoryId);

  public ResponseEntity<?> getAllDeActiveSubCategory(Long userCategoryId);

  public ResponseEntity<?> activeOrDeActiveSubCategory(Long subCategoryId, boolean active);

  public boolean subCategoryValidOrNot(List<Long> subCategoryId);

}
