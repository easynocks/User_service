package com.msk.user.controller;

import com.msk.user.service.AdminService;
import com.msk.user.service.UserProfileService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * This Is An Admin Controller Class.
 *
 * @author Kousik Manik
 */
@RestController
@RequestMapping("/api/v1/admin")
@Validated
public class AdminController {

  @Autowired
  private AdminService adminService;

  @Autowired
  private UserProfileService userProfileService;

  @Autowired
  private HttpServletRequest request;

  @GetMapping("/platform/analytics")
  public ResponseEntity<?> getPlatformAnalytics() {
    return adminService.getPlatformAnalytics();
  }

  @GetMapping("/get/all/user/details")
  public ResponseEntity<?> getAllUserList(@RequestParam Integer pageNo, @RequestParam Integer pageSize,
                                          @RequestParam(required = false) Long lastCreatedAtMs,
                                          @RequestParam(required = false) Long lastId,
                                          @RequestParam(required = false) Double radiusKm,
                                          @RequestParam(required = false) boolean location) {
    return adminService.getAllUserList(pageNo, pageSize, lastCreatedAtMs, lastId, request, radiusKm, location);
  }

  @PutMapping("/deActive/user")
  public ResponseEntity<?> updateUserStatus(@Valid @RequestParam Long userId,
                                          @RequestParam boolean active) {
    return adminService.updateUserStatus(userId, active);
  }

  @GetMapping("/by-id")
  public ResponseEntity<?> getUserProfileById(@Valid @RequestParam @NotNull(message = "userId cannot be null")
                                              Long userId) {
    return userProfileService.getUserProfileById(userId);
  }

  @GetMapping("/all/skills/by-id")
  public ResponseEntity<?> getAllUserSkillsByUserId(@Valid @RequestParam @NotNull(message = "userId cannot be null")
                                                    Long userId) {
    return userProfileService.getAllUserSkillsByUserId(userId);
  }

}
