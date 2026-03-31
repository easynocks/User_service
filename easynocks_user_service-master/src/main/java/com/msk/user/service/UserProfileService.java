package com.msk.user.service;

import com.easynoks.database.dto.jwt.JwtPayloadDto;
import com.easynoks.database.dto.request.EditUserProfileRequestDto;
import com.easynoks.database.dto.request.UserUpdateSkillRequestDto;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;

/**
 * This is a User profile service Interfaces class.
 *
 * @author Kousik Manik
 */
public interface UserProfileService {

  public ResponseEntity<?> getUserProfile(HttpServletRequest httpServletRequest, JwtPayloadDto jwtPayloadDto);

  public ResponseEntity<?> editUserProfile(EditUserProfileRequestDto editUserProfileRequestDto,
                                           HttpServletRequest request, JwtPayloadDto jwtPayloadDto);

  public ResponseEntity<?> updateUserSkills(UserUpdateSkillRequestDto dto,
                                            HttpServletRequest request, JwtPayloadDto jwtPayloadDto);

  public ResponseEntity<?> getAllUserSkills(JwtPayloadDto jwtPayloadDto);

  public ResponseEntity<?> getUserProfileById(Long userId);

  public ResponseEntity<?> getAllUserSkillsByUserId(Long userId);

  public ResponseEntity<?> getStatsAsAnExpert(JwtPayloadDto jwtPayloadDto);

}
