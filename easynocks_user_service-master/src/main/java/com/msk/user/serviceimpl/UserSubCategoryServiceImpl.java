package com.msk.user.serviceimpl;

import com.easynoks.database.model.UserSubCategory;
import com.easynoks.database.repository.UserCategoryRepository;
import com.easynoks.database.repository.UserSubCategoryRepository;
import com.msk.user.response.BaseResponse;
import com.msk.user.service.UserSubCategoryService;
import java.util.Collections;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Repository;

/**
 * This is a user sub category service implementation.
 *
 * @author Kousik Manik
 */
@Repository
public class UserSubCategoryServiceImpl implements UserSubCategoryService {

  @Autowired
  private UserCategoryRepository userCategoryRepository;

  @Autowired
  private UserSubCategoryRepository userSubCategoryRepository;

  @Autowired
  private BaseResponse baseResponse;

  private static final Logger logger = LoggerFactory.getLogger(UserSubCategoryServiceImpl.class);

  /**
   * Creates a new user sub-category under a given user category.
   *
   * @param subCategoryName the name of the sub-category to create
   * @param userCategoryId  the ID of the parent user category
   * @return a {@link ResponseEntity} with success or error response
   */
  @Override
  public ResponseEntity<?> createUserSubCategory(String subCategoryName, Long userCategoryId) {
    final String methodName = "createUserSubCategory";
    logger.info("[{}] Request received → subCategoryName='{}', userCategoryId={}",
        methodName, subCategoryName, userCategoryId);

    try {

      if (!userCategoryRepository.existsById(userCategoryId)) {
        logger.warn("[{}] No user category found with ID: {}", methodName, userCategoryId);
        return baseResponse.errorResponse(HttpStatus.BAD_REQUEST, "User category not found");
      }

      String trimmedName = subCategoryName.trim();
      if (userSubCategoryRepository.existsBySubCategoryName(trimmedName)) {
        logger.warn("[{}] Duplicate sub-category name detected: '{}'", methodName, trimmedName);
        return baseResponse.errorResponse(HttpStatus.CONFLICT, "Sub-category name already exists");
      }

      // Save sub-category
      UserSubCategory userSubCategory = new UserSubCategory();
      userSubCategory.setUserCategoryId(userCategoryId);
      userSubCategory.setSubCategoryName(trimmedName);
      userSubCategoryRepository.save(userSubCategory);

      logger.info("[{}] Sub-category '{}' created successfully under userCategoryId={}",
          methodName, trimmedName, userCategoryId);
      return baseResponse.successResponse("Sub-category created successfully");

    } catch (Exception e) {
      logger.error("[{}] Exception occurred while creating sub-category: {}", methodName, e.getMessage(), e);
      return baseResponse.errorResponse(HttpStatus.INTERNAL_SERVER_ERROR,
          "An error occurred while creating sub-category");
    }
  }

  /**
   * Fetches all active sub-categories under a given user category.
   *
   * @param userCategoryId the parent user category ID
   * @return a {@link ResponseEntity} containing active sub-categories or an empty list
   */
  @Override
  public ResponseEntity<?> getAllActiveSubCategory(Long userCategoryId) {
    final String methodName = "getAllActiveSubCategory";
    long start = System.currentTimeMillis();
    logger.info("[{}] - Request received to fetch all ACTIVE sub-categories for userCategoryId={}",
        methodName, userCategoryId);

    try {
      List<UserSubCategory> subCategoryList = userSubCategoryRepository
          .findAllByActiveAndUserCategoryIdSorted(true, userCategoryId);

      if (subCategoryList.isEmpty()) {
        logger.info("[{}] - No ACTIVE sub-categories found for userCategoryId={} (took {} ms)",
            methodName, userCategoryId, System.currentTimeMillis() - start);
        return baseResponse.successResponse(Collections.emptyList());
      }

      logger.info("[{}] - Found {} ACTIVE sub-categories for userCategoryId={} (took {} ms)",
          methodName, subCategoryList.size(), userCategoryId, System.currentTimeMillis() - start);
      return baseResponse.successResponse(subCategoryList);

    } catch (Exception e) {
      logger.error("[{}] - Error fetching ACTIVE sub-categories for userCategoryId={}: {} (took {} ms)",
          methodName, userCategoryId, e.getMessage(), System.currentTimeMillis() - start, e);
      return baseResponse.errorResponse(HttpStatus.INTERNAL_SERVER_ERROR,
          "Failed to fetch ACTIVE sub-categories");
    }
  }


  /**
   * Fetches all deactive sub-categories under a given user category.
   *
   * @param userCategoryId the parent user category ID
   * @return a {@link ResponseEntity} containing deactive sub-categories or an empty list
   */
  @Override
  public ResponseEntity<?> getAllDeActiveSubCategory(Long userCategoryId) {
    final String methodName = "getAllDeActiveSubCategory";
    long start = System.currentTimeMillis();
    logger.info("[{}] - Request received to fetch all DEACTIVE sub-categories for userCategoryId={}",
        methodName, userCategoryId);

    try {
      List<UserSubCategory> subCategoryList = userSubCategoryRepository
          .findAllByActiveAndUserCategoryIdSorted(false, userCategoryId);

      if (subCategoryList.isEmpty()) {
        logger.info("[{}] - No DEACTIVE sub-categories found for userCategoryId={} (took {} ms)",
            methodName, userCategoryId, System.currentTimeMillis() - start);
        return baseResponse.successResponse(Collections.emptyList());
      }

      logger.info("[{}] - Found {} DEACTIVE sub-categories for userCategoryId={} (took {} ms)",
          methodName, subCategoryList.size(), userCategoryId, System.currentTimeMillis() - start);
      return baseResponse.successResponse(subCategoryList);

    } catch (Exception e) {
      logger.error("[{}] - Error fetching DEACTIVE sub-categories for userCategoryId={}: {} (took {} ms)",
          methodName, userCategoryId, e.getMessage(), System.currentTimeMillis() - start, e);
      return baseResponse.errorResponse(HttpStatus.INTERNAL_SERVER_ERROR,
          "Failed to fetch DEACTIVE sub-categories");
    }
  }


  /**
   * Activates or deactivates a sub-category based on its ID.
   *
   * <p>This method updates the {@code active} flag of the sub-category record identified by
   * {@code subCategoryId}. If the sub-category is not found, it returns a 404 response.</p>
   *
   * @param subCategoryId the ID of the sub-category to update
   * @param active        the new active status (true = activate, false = deactivate)
   * @return a {@link ResponseEntity} indicating success or failure
   */
  @Override
  public ResponseEntity<?> activeOrDeActiveSubCategory(Long subCategoryId, boolean active) {
    final String methodName = "activeOrDeActiveSubCategory";
    long start = System.currentTimeMillis();
    logger.info("[{}] - Request received to {} sub-category with ID={}",
        methodName, active ? "ACTIVATE" : "DEACTIVATE", subCategoryId);

    try {
      // Validate input
      if (subCategoryId == null || subCategoryId <= 0) {
        logger.warn("[{}] - Invalid subCategoryId: {}", methodName, subCategoryId);
        return baseResponse.errorResponse(HttpStatus.BAD_REQUEST, "Invalid subCategoryId");
      }

      long updatedAtMs = System.currentTimeMillis();

      // Update using native repository query
      int updatedRows = userSubCategoryRepository.updateActiveStatusById(subCategoryId, active, updatedAtMs);

      if (updatedRows == 0) {
        logger.warn("[{}] - No sub-category found with ID={}", methodName, subCategoryId);
        return baseResponse.errorResponse(HttpStatus.NOT_FOUND, "Sub-category not found");
      }

      logger.info("[{}] - Sub-category with ID={} successfully {} (took {} ms)",
          methodName, subCategoryId, active ? "activated" : "deactivated", System.currentTimeMillis() - start);

      return baseResponse.successResponse("Sub-category " + (active ? "activated" : "deactivated")
          + " successfully");

    } catch (Exception e) {
      logger.error("[{}] - Error updating sub-category with ID={}: {} (took {} ms)",
          methodName, subCategoryId, e.getMessage(), System.currentTimeMillis() - start, e);
      return baseResponse.errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to update sub-category");
    }
  }

  /**
   * Validates whether all given sub-category IDs are active.
   * <p>
   * This method checks if each provided sub-category ID exists and is marked as active
   * in the database. It compares the count of active sub-categories returned by the
   * repository with the total number of provided IDs.
   * </p>
   *
   * @param subCategoryId a list of sub-category IDs to validate
   * @return {@code true} if all provided sub-category IDs are active, {@code false} otherwise
   */
  @Override
  public boolean subCategoryValidOrNot(List<Long> subCategoryId) {
    if (subCategoryId == null || subCategoryId.isEmpty()) {
      logger.warn("subCategoryValidOrNot called with null or empty subCategoryId list.");
      return false;
    }

    try {
      long activeCount = userSubCategoryRepository.countActiveIds(subCategoryId);
      boolean allValid = activeCount == subCategoryId.size();

      if (allValid) {
        logger.info("✅ All sub-category IDs are valid and active. IDs: {} | Active Count: {}",
            subCategoryId, activeCount);
      } else {
        logger.warn("⚠️ Some sub-category IDs are inactive or invalid. IDs: {} | Active Count: {} | Expected: {}",
            subCategoryId, activeCount, subCategoryId.size());
      }

      return allValid;
    } catch (Exception e) {
      logger.error("❌ Error occurred while validating sub-category IDs: {}", subCategoryId, e);
      return false;
    }
  }


}
