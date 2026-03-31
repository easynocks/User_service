package com.msk.user.service;

import com.easynoks.database.dto.jwt.JwtPayloadDto;
import org.springframework.http.ResponseEntity;

/**
 * This is a user in-app notification service interface class.
 *
 * @author Kousik Manik
 */
public interface UserInAppNotificationService {

  public ResponseEntity<?> getAllNotification(int pageNo, int pageSize, boolean read, JwtPayloadDto jwtPayloadDto);

  public ResponseEntity<?> markAsRead(String notificationId, JwtPayloadDto jwtPayloadDto);

  public ResponseEntity<?> markAsAllRead(JwtPayloadDto jwtPayloadDto);

}
