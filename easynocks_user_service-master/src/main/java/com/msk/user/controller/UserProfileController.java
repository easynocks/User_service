package com.msk.user.controller;

import com.easynoks.database.dto.request.EditUserProfileRequestDto;
import com.easynoks.database.dto.request.UserUpdateSkillRequestDto;
import com.msk.user.service.UserProfileService;
import com.msk.user.utility.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * This is a user profile controller class.
 *
 * @author Kousik Manik
 */
@RestController
@RequestMapping("/api/v1/user-profile")
public class UserProfileController {

  @Autowired
  private UserProfileService userProfileService;

  @Autowired
  private HttpServletRequest httpServletRequest;

  @Autowired
  private JwtUtils jwtUtils;

  @GetMapping("/me")
  public ResponseEntity<?> getUserProfile() {
    return userProfileService.getUserProfile(httpServletRequest, jwtUtils.extractJwtPayload());
  }

  @PutMapping("/edit")
  public ResponseEntity<?> editUserProfile(@RequestBody EditUserProfileRequestDto editUserProfileRequestDto) {
    return userProfileService.editUserProfile(editUserProfileRequestDto, httpServletRequest,
        jwtUtils.extractJwtPayload());
  }

  @PutMapping("/update/skills")
  public ResponseEntity<?> updateUserSkills(@RequestBody UserUpdateSkillRequestDto dto) {
    return userProfileService.updateUserSkills(dto, httpServletRequest, jwtUtils.extractJwtPayload());
  }

  @GetMapping("/all/skills")
  public ResponseEntity<?> getAllUserSkills() {
    return userProfileService.getAllUserSkills(jwtUtils.extractJwtPayload());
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

  @GetMapping("/stats/as-a-expert")
  public ResponseEntity<?> getStatsAsAnExpert() {
    return userProfileService.getStatsAsAnExpert(jwtUtils.extractJwtPayload());
  }
}
