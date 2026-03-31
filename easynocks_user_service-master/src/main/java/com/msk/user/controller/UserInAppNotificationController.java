package com.msk.user.controller;

import com.easynoks.database.constant.Literal;
import com.msk.user.service.UserInAppNotificationService;
import com.msk.user.utility.JwtUtils;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * This is a user in app notification controller class.
 *
 * @author Kousik Manik
 */
@RestController
@RequestMapping("/api/v1/user/notification")
public class UserInAppNotificationController {

  @Autowired
  private UserInAppNotificationService userInAppNotificationService;

  @Autowired
  private JwtUtils jwtUtils;

  @GetMapping("/all")
  public ResponseEntity<?> getAllNotification(@RequestParam(defaultValue = Literal.ZERO_STRING)
                                              @Min(Literal.ZERO_VALUE)
                                              int pageNo,
                                              @RequestParam(defaultValue = Literal.TEN_STRING)
                                              @Min(Literal.ONE_VALUE)
                                              @Max(Literal.FIFTY_VALUE)
                                              int pageSize,
                                              @RequestParam(defaultValue = Literal.FALSE_VALUE)
                                              boolean read) {
    return userInAppNotificationService.getAllNotification(pageNo, pageSize, read, jwtUtils.extractJwtPayload());
  }

  @PatchMapping("/mark-as-read")
  public ResponseEntity<?> markAsRead(@Valid @RequestParam
                                       @NotNull(message = "notificationId cannot be null")
                                       @NotEmpty(message = "notificationId cannot be empty")
                                       @NotBlank(message = "notificationId cannot be blank") String notificationId) {
    return userInAppNotificationService.markAsRead(notificationId, jwtUtils.extractJwtPayload());
  }

  @PatchMapping("/mark-as-all-read")
  public ResponseEntity<?> markAsAllRead() {
    return userInAppNotificationService.markAsAllRead(jwtUtils.extractJwtPayload());
  }

}
