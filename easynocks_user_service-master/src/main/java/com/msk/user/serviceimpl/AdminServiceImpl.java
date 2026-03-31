package com.msk.user.serviceimpl;

import com.easynoks.database.constant.Literal;
import com.easynoks.database.dto.response.UserLocationProjection;
import com.easynoks.database.enums.UserStatus;
import com.easynoks.database.model.analytics.PlatformAnalytics;
import com.easynoks.database.model.auth.User;
import com.easynoks.database.repository.PlatformAnalyticsRepository;
import com.easynoks.database.repository.UserRepository;
import com.easynoks.database.utility.DbUtility;
import com.msk.user.response.BaseResponse;
import com.msk.user.service.AdminService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

/**
 * This Is a admin service implementation class.
 *
 * @author Kousik Manik
 */
@Service
public class AdminServiceImpl implements AdminService {

  @Autowired
  private PlatformAnalyticsRepository platformAnalyticsRepository;

  @Autowired
  private UserRepository userRepository;

  @Autowired
  private BaseResponse baseResponse;

  private static final Logger logger = LoggerFactory.getLogger(AdminServiceImpl.class);

  /**
   * Fetches the current platform analytics data.
   *
   * @return {@link ResponseEntity} containing platform analytics information
   */
  @Override
  public ResponseEntity<?> getPlatformAnalytics() {

    logger.info("Fetching platform analytics");

    try {
      Optional<PlatformAnalytics> optional =
          platformAnalyticsRepository.findById((long) Literal.ONE_VALUE);

      if (optional.isPresent()) {
        logger.debug("Platform analytics found");
        return baseResponse.successResponse(optional.get());
      }

      logger.warn("Platform analytics not found for id={}", Literal.ONE_VALUE);
      return baseResponse.errorResponse(
          HttpStatus.NOT_FOUND,
          "Platform analytics data not found"
      );

    } catch (Exception ex) {
      logger.error("Error occurred while fetching platform analytics", ex);
      return baseResponse.errorResponse(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Failed to fetch platform analytics"
      );
    }
  }

  /**
   * Fetches users using cursor-based pagination for large datasets.
   * This method supports efficient pagination for very large user tables.
   * For the first request, lastCreatedAtMs and lastId should be null.
   * For subsequent requests, pass the last user's createdAtMs and id
   * received from the previous response to fetch the next batch.
   * Page number is only used for the initial request. Cursor-based
   * pagination ignores offsets to maintain constant performance.
   *
   * @param pageNo          page number (used only for the initial request)
   * @param pageSize        number of records to fetch (maximum 50)
   * @param lastCreatedAtMs cursor timestamp from the previous response
   * @param lastId          cursor id from the previous response
   * @return response containing user list and cursor information
   */
  @Override
  public ResponseEntity<?> getAllUserList(
      Integer pageNo,
      Integer pageSize,
      Long lastCreatedAtMs,
      Long lastId,
      HttpServletRequest request,
      Double radiusKm,
      boolean location
  ) {

    final String latHeader = request.getHeader(Literal.X_Latitude);
    final String lonHeader = request.getHeader(Literal.X_Longitude);

    logger.info(
        "Fetching user list | pageNo={}, pageSize={}, lastCreatedAtMs={}, lastId={}, location={}",
        pageNo, pageSize, lastCreatedAtMs, lastId, location
    );

    try {

      /* ================= SAFE PAGINATION ================= */

      int safePageNo = (pageNo == null || pageNo < 0)
          ? Literal.ZERO_VALUE
          : pageNo;

      int safePageSize = (pageSize == null)
          ? Literal.TEN_VALUE
          : Math.min(Math.max(pageSize, Literal.ONE_VALUE), Literal.FIFTY_VALUE);

      PageRequest pageRequest = PageRequest.of(safePageNo, safePageSize);

      List<UserLocationProjection> users;

      boolean firstPage = (lastCreatedAtMs == null || lastId == null);

      /* ================= FIRST PAGE ================= */

      if (firstPage) {

        logger.info("Fetching first batch (no cursor)");

        if (location) {

          if (radiusKm == null) {
            return baseResponse.errorResponse(
                HttpStatus.BAD_REQUEST,
                "radiusKm cannot be null in loaction based search"
            );
          }

          double lat = 0.0;
          double lon = 0.0;
          try {
            lat = Double.parseDouble(latHeader);
            lon = Double.parseDouble(lonHeader);
          } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid latitude or longitude format");
          }

          users = userRepository.fetchFirstUsersByLocation(
              lat,
              lon,
              radiusKm,
              pageRequest
          );

        } else {

          users = userRepository.fetchFirstUsers(pageRequest);
        }

      } else {

        logger.info(
            "Fetching next batch using cursor [createdAtMs={}, id={}]",
            lastCreatedAtMs,
            lastId
        );

        if (location) {
          if (radiusKm == null) {
            return baseResponse.errorResponse(
                HttpStatus.BAD_REQUEST,
                "radiusKm cannot be null in loaction based search"
            );
          }
          double lat = 0.0;
          double lon = 0.0;
          try {
            lat = Double.parseDouble(latHeader);
            lon = Double.parseDouble(lonHeader);
          } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid latitude or longitude format");
          }

          users = userRepository.fetchNextUsersByLocation(
              lat,
              lon,
              radiusKm,
              lastCreatedAtMs,
              lastId,
              pageRequest
          );

        } else {
          users = userRepository.fetchNextUsers(
              lastCreatedAtMs,
              lastId,
              pageRequest
          );
        }
      }

      logger.info("Fetched {} users", users.size());

      /* ================= RESPONSE ================= */

      Map<String, Object> response = new HashMap<>(4);

      response.put(Literal.data, users);

      if (!users.isEmpty()) {
        UserLocationProjection lastUser = users.getLast();

        response.put("lastId", lastUser.getId());
        response.put("lastCreatedAtMs", lastUser.getCreatedAtMs());
      } else {
        response.put("lastId", lastId);
        response.put("lastCreatedAtMs", lastCreatedAtMs);
      }

      return baseResponse.successResponse(response);

    } catch (IllegalArgumentException ex) {

      logger.warn("Invalid request parameters: {}", ex.getMessage());

      return baseResponse.errorResponse(
          HttpStatus.BAD_REQUEST,
          ex.getMessage()
      );

    } catch (Exception ex) {

      logger.error("Failed to fetch user list", ex);

      return baseResponse.errorResponse(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Failed to fetch user list"
      );
    }
  }


  /**
   * Deactivates a user by updating the user status to BLOCKED.
   * This method disables the user account identified by the given userId.
   * If the user does not exist, a NOT_FOUND response is returned.
   * Any unexpected error results in an INTERNAL_SERVER_ERROR response.
   */
  @Override
  public ResponseEntity<?> updateUserStatus(Long userId, boolean active) {

    logger.info("Updating user status | userId={} | active={}", userId, active);

    try {
      // ✅ Validate input
      if (userId == null || userId <= 0) {
        logger.warn("Invalid userId provided: {}", userId);
        return baseResponse.errorResponse(
            HttpStatus.BAD_REQUEST,
            "Invalid user ID"
        );
      }

      // ✅ Determine status
      UserStatus newStatus = active ? UserStatus.ACTIVE : UserStatus.BLOCKED;

      // ✅ Perform update
      int updatedRows = userRepository.updateUserStatus(
          userId,
          newStatus,
          DbUtility.getCurrentMilli()
      );

      // ✅ If no user updated
      if (updatedRows == 0) {
        logger.warn("User not found | userId={}", userId);
        return baseResponse.errorResponse(
            HttpStatus.NOT_FOUND,
            "User not found"
        );
      }

      // ✅ Success message based on action
      String message = active
          ? "User activated successfully"
          : "User deactivated successfully";

      logger.info("{} | userId={}", message, userId);

      return baseResponse.successResponse(message);

    } catch (Exception ex) {
      logger.error("Failed to update user status | userId={}", userId, ex);

      return baseResponse.errorResponse(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Failed to update user status"
      );
    }
  }

}
