package com.msk.user.serviceimpl;

import com.easynoks.database.constant.Literal;
import com.easynoks.database.dto.jwt.JwtPayloadDto;
import com.easynoks.database.model.mongo.InAppNotification;
import com.easynoks.database.repository.mongoRepo.InAppNotificationRepository;
import com.easynoks.database.repository.mongoTemplateRepo.InAppNotificationMongoTemplateRepo;
import com.msk.user.response.BaseResponse;
import com.msk.user.service.UserInAppNotificationService;
import java.util.HashMap;
import java.util.Map;
import lombok.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

/**
 * This is a user in app notification service implementation class.
 *
 * @author Kousik Manik
 */
@Service
public class UserInAppNotificationServiceImpl implements UserInAppNotificationService {
  
  @Autowired
  private InAppNotificationRepository inAppNotificationRepository;
  
  @Autowired
  private InAppNotificationMongoTemplateRepo inAppNotificationMongoTemplateRepo;
  
  @Autowired
  private BaseResponse baseResponse;
  
  private static final Logger logger = LoggerFactory.getLogger(UserInAppNotificationServiceImpl.class);


  /**
   * Fetches paginated in-app notifications for the authenticated user.
   *
   * @param pageNo zero-based page index
   * @param pageSize number of records per page
   * @param jwtPayloadDto authenticated user payload
   * @return paginated list of notifications
   */
  @Override
  public ResponseEntity<?> getAllNotification(
      int pageNo,
      int pageSize,
      boolean read,
      JwtPayloadDto jwtPayloadDto
  ) {

    try {

      Long userId = Long.valueOf(jwtPayloadDto.getUserId());

      // Defensive pagination defaults
      pageNo = Math.max(pageNo, Literal.ZERO_VALUE);
      pageSize = Math.min(Math.max(pageSize, Literal.ONE_VALUE), Literal.FIFTY_VALUE);

      PageRequest pageRequest =
          PageRequest.of(pageNo, pageSize);

      Page<@NonNull InAppNotification> notificationPage;

      if (read) {
        notificationPage =
            inAppNotificationRepository
                .findByUserIdAndIsReadFalseOrderByCreatedAtMsDesc(userId, pageRequest);
      } else {
        notificationPage =
            inAppNotificationRepository
                .findByUserIdOrderByCreatedAtMsDesc(userId, pageRequest);
      }

      Map<String, Object> response = new HashMap<>();
      response.put(Literal.data, notificationPage.getContent());
      response.put(Literal.currentPage, notificationPage.getNumber());
      response.put(Literal.pageSize, notificationPage.getSize());
      response.put(Literal.totalPages, notificationPage.getTotalPages());
      response.put(Literal.totalElements, notificationPage.getTotalElements());
      response.put(Literal.hasNext, notificationPage.hasNext());
      response.put(Literal.hasPrevious, notificationPage.hasPrevious());

      return baseResponse.successResponse(response);

    } catch (Exception ex) {

      logger.error(
          "Failed to fetch notifications | userId={}, pageNo={}, pageSize={}",
          jwtPayloadDto.getUserId(),
          pageNo,
          pageSize,
          ex
      );

      return baseResponse.errorResponse(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Failed to fetch notifications"
      );
    }
  }

  /**
   * Marks a specific in-app notification as read for the authenticated user.
   * This method validates ownership of the notification by user ID and updates
   * the read status atomically. If the notification is already marked as read or
   * does not belong to the user, no update will occur.
   *
   * @param notificationId the unique identifier of the notification to be marked as read
   * @param jwtPayloadDto authenticated user payload containing user details
   * @return {@link ResponseEntity} indicating success or failure
   */
  @Override
  public ResponseEntity<?> markAsRead(
      String notificationId,
      JwtPayloadDto jwtPayloadDto
  ) {

    try {

      Long userId = Long.valueOf(jwtPayloadDto.getUserId());

      logger.info(
          "Mark notification as read request received | notificationId={}, userId={}",
          notificationId,
          userId
      );

      long updatedCount =
          inAppNotificationMongoTemplateRepo
              .markNotificationAsRead(notificationId, userId);

      if (updatedCount == 0) {
        logger.warn(
            "No notification updated (already read or not found) | notificationId={}, userId={}",
            notificationId,
            userId
        );
      } else {
        logger.info(
            "Notification marked as read successfully | notificationId={}, userId={}",
            notificationId,
            userId
        );
      }

      return baseResponse.successResponse(
          "Notification marked as read"
      );

    } catch (Exception ex) {

      logger.error(
          "Failed to mark notification as read | notificationId={}, userId={}",
          notificationId,
          jwtPayloadDto.getUserId(),
          ex
      );

      return baseResponse.errorResponse(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Failed to update notification status"
      );
    }
  }

  /**
   * Marks all unread in-app notifications as read for the authenticated user.
   * This method performs a bulk update operation to mark all unread notifications
   * belonging to the user as read in a single database call.
   *
   * @param jwtPayloadDto authenticated user payload containing user details
   * @return {@link ResponseEntity} indicating success or failure
   */
  @Override
  public ResponseEntity<?> markAsAllRead(
      JwtPayloadDto jwtPayloadDto
  ) {

    try {

      Long userId = Long.valueOf(jwtPayloadDto.getUserId());

      logger.info(
          "Mark all notifications as read request received | userId={}",
          userId
      );

      long updatedCount =
          inAppNotificationMongoTemplateRepo
              .markAllUnreadAsRead(userId);

      logger.info(
          "All unread notifications marked as read | userId={}, updatedCount={}",
          userId,
          updatedCount
      );

      return baseResponse.successResponse(
          "All notifications marked as read"
      );

    } catch (Exception ex) {

      logger.error(
          "Failed to mark all notifications as read | userId={}",
          jwtPayloadDto.getUserId(),
          ex
      );

      return baseResponse.errorResponse(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Failed to update notification status"
      );
    }
  }
}
