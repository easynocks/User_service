package com.msk.user.serviceimpl;

import com.easynoks.database.model.UserCategory;
import com.easynoks.database.repository.UserCategoryRepository;
import com.msk.user.response.BaseResponse;
import com.msk.user.service.UserCategoryService;
import java.util.Collections;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

/**
 * This is a user category service implementation class.
 *
 * @author Kousik Manik
 */
@Service
public class UserCategoryServiceImpl implements UserCategoryService {

  @Autowired
  private UserCategoryRepository userCategoryRepository;

  @Autowired
  private BaseResponse baseResponse;

  private static final Logger logger = LoggerFactory.getLogger(UserCategoryServiceImpl.class);


  /**
   * Creates a new {@link UserCategory} if it does not already exist.
   *
   * <p>This method performs the following steps:
   * <ul>
   *   <li>Validates and trims the provided category name.</li>
   *   <li>Checks if a category with the same name already exists.</li>
   *   <li>If not present, creates and saves a new category record.</li>
   *   <li>Returns an appropriate success or error response.</li>
   * </ul>
   *
   * @param categoryName the name of the category to create (must not be null or blank)
   * @return a {@link ResponseEntity} containing a success or error response
   */
  @Override
  public ResponseEntity<?> createUserCategory(String categoryName) {
    final String methodName = "createUserCategory";
    logger.info("[{}] - Request received to create category: '{}'", methodName, categoryName);

    try {
      if (categoryName == null || categoryName.trim().isEmpty()) {
        logger.warn("[{}] - Invalid input: category name is null or blank", methodName);
        return baseResponse.errorResponse(HttpStatus.BAD_REQUEST, "Category name cannot be empty");
      }

      String normalizedName = categoryName.trim();

      if (userCategoryRepository.existsByCategoryName(normalizedName)) {
        logger.info("[{}] - Category '{}' already exists", methodName, normalizedName);
        return baseResponse.errorResponse(HttpStatus.CONFLICT, "Category already exists");
      }

      UserCategory userCategory = new UserCategory();
      userCategory.setCategoryName(normalizedName);
      userCategoryRepository.save(userCategory);

      logger.info("[{}] - Category '{}' created successfully", methodName, normalizedName);
      return baseResponse.successResponse("Category created successfully");

    } catch (Exception e) {
      logger.error("[{}] - Error while creating category '{}': {}", methodName, categoryName, e.getMessage(), e);
      return baseResponse.errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to create category");
    }
  }


  /**
   * Fetches all active user categories sorted by creation time (descending).
   *
   * @return a {@link ResponseEntity} containing a list of active categories or an error response
   */
  @Override
  public ResponseEntity<?> getAllActiveCategory() {
    final String methodName = "getAllActiveCategory";
    long start = System.currentTimeMillis();
    logger.info("[{}] - Request received to fetch all ACTIVE categories", methodName);

    try {
      List<UserCategory> userCategoryList = userCategoryRepository.findAllByActiveSorted(true);

      if (userCategoryList.isEmpty()) {
        logger.info("[{}] - No active categories found (took {} ms)", methodName, System.currentTimeMillis() - start);
        return baseResponse.successResponse(Collections.emptyList());
      }

      logger.info("[{}] - Found {} active categories (took {} ms)",
          methodName, userCategoryList.size(), System.currentTimeMillis() - start);

      return baseResponse.successResponse(userCategoryList);

    } catch (Exception e) {
      logger.error("[{}] - Error fetching active categories: {} (took {} ms)",
          methodName, e.getMessage(), System.currentTimeMillis() - start, e);
      return baseResponse.errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to fetch active categories");
    }
  }

  /**
   * Fetches all deactivated user categories sorted by creation time (descending).
   *
   * @return a {@link ResponseEntity} containing a list of deactivated categories or an error response
   */
  @Override
  public ResponseEntity<?> getAllDeActiveCategory() {
    final String methodName = "getAllDeActiveCategory";
    long start = System.currentTimeMillis();
    logger.info("[{}] - Request received to fetch all DEACTIVE categories", methodName);

    try {
      List<UserCategory> userCategoryList = userCategoryRepository.findAllByActiveSorted(false);

      if (userCategoryList.isEmpty()) {
        logger.info("[{}] - No deactive categories found (took {} ms)", methodName, System.currentTimeMillis() - start);
        return baseResponse.successResponse(Collections.emptyList());
      }

      logger.info("[{}] - Found {} deactive categories (took {} ms)",
          methodName, userCategoryList.size(), System.currentTimeMillis() - start);

      return baseResponse.successResponse(userCategoryList);

    } catch (Exception e) {
      logger.error("[{}] - Error fetching deactive categories: {} (took {} ms)",
          methodName, e.getMessage(), System.currentTimeMillis() - start, e);
      return baseResponse.errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to fetch deactive categories");
    }
  }

  /**
   * Updates the active/deactive status of a category based on its category name.
   *
   * <p>This method updates the {@code active} flag of the category record identified by
   * {@code categoryName}. If the category is not found, it returns a 404 response.</p>
   *
   * @param categoryName the name (key) of the category to update
   * @param active the new active status (true = activate, false = deactivate)
   * @return a {@link ResponseEntity} indicating success or failure
   */
  @Override
  public ResponseEntity<?> activeOrDeActiveCategory(String categoryName, boolean active) {
    final String methodName = "activeOrDeActiveCategory";
    long start = System.currentTimeMillis();
    logger.info("[{}] - Request received to {} category: '{}'",
        methodName, active ? "ACTIVATE" : "DEACTIVATE", categoryName);

    try {
      if (categoryName == null || categoryName.trim().isEmpty()) {
        logger.warn("[{}] - Invalid category name (null or blank)", methodName);
        return baseResponse.errorResponse(HttpStatus.BAD_REQUEST, "Category name cannot be empty");
      }

      String normalizedName = categoryName.trim();
      long updatedAtMs = System.currentTimeMillis();

      int updatedRows = userCategoryRepository.updateActiveByCategoryName(normalizedName, active, updatedAtMs);

      if (updatedRows == 0) {
        logger.warn("[{}] - No category found with name '{}'", methodName, normalizedName);
        return baseResponse.errorResponse(HttpStatus.NOT_FOUND, "Category not found");
      }

      logger.info("[{}] - Category '{}' successfully {} (took {} ms)",
          methodName, normalizedName, active ? "activated" : "deactivated", System.currentTimeMillis() - start);

      return baseResponse.successResponse("Category " + (active ? "activated" : "deactivated") + " successfully");

    } catch (Exception e) {
      logger.error("[{}] - Error updating category '{}': {} (took {} ms)",
          methodName, categoryName, e.getMessage(), System.currentTimeMillis() - start, e);
      return baseResponse.errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to update category");
    }
  }

  /**
   * Checks whether all the provided category IDs exist in the database
   * and are marked as active.
   *
   * <p>This method compares the total number of active category records found
   * against the number of IDs provided. If all IDs exist and are active,
   * the method returns {@code true}. Otherwise, it returns {@code false}.
   *
   * @param categoryIds List of category IDs to validate.
   * @return {@code true} if all IDs exist and are active; {@code false} otherwise.
   */
  @Override
  public boolean categoryValidOrNot(List<Long> categoryIds) {
    if (categoryIds == null || categoryIds.isEmpty()) {
      logger.warn("categoryValidOrNot called with null or empty categoryIds.");
      return false;
    }

    try {
      long activeCount = userCategoryRepository.countActiveIds(categoryIds);
      boolean allValid = activeCount == categoryIds.size();

      logger.info("Validating categories: {} | Active Count: {} | All Valid: {}",
          categoryIds, activeCount, allValid);

      return allValid;
    } catch (Exception e) {
      logger.error("Error validating category IDs: {}", categoryIds, e);
      return false;
    }
  }
}
