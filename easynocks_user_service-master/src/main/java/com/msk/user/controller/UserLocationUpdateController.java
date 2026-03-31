package com.msk.user.controller;

import com.msk.user.service.UserLocationUpdateService;
import com.msk.user.utility.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * This is a user location update controller.
 *
 * @author Kousik Manik
 */
@RestController
@RequestMapping("/api/v1/user/location")
public class UserLocationUpdateController {

  @Autowired
  private UserLocationUpdateService userLocationUpdateService;

  @Autowired
  private HttpServletRequest httpServletRequest;

  @Autowired
  private JwtUtils jwtUtils;

  @PostMapping("/update")
  public Mono<Boolean> updateUserCurrentLocation() {
    return userLocationUpdateService.updateUserCurrentLocation(httpServletRequest, jwtUtils.extractJwtPayload());
  }

}
