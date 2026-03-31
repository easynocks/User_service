package com.msk.user.service;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;

/**
 * This Is an admin Service Interface Class.
 *
 * @author Kousik Manik
 */
public interface AdminService {

  public ResponseEntity<?> getPlatformAnalytics();

  public ResponseEntity<?> getAllUserList(Integer pageNo, Integer pageSize, Long lastCreatedAtMs,
                                          Long lastId, HttpServletRequest request, Double radiusKm, boolean location);

  public ResponseEntity<?> updateUserStatus(Long userId, boolean active);

}
