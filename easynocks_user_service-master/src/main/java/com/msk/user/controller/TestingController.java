package com.msk.user.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Testing controller.
 */
@RestController
public class TestingController {

  /**
   * checking .
   *
   * @param jwt @{@link Jwt}
   * @return @{@link String}
   */
  @GetMapping("/profile")
  public String profile(@AuthenticationPrincipal Jwt jwt) {
    String userId = jwt.getClaim("userId");
    String name = jwt.getClaim("fullName");
    String role = jwt.getClaim("mobileNumber");
    return "User: " + name + " (id=" + userId + ", mobileNumber=" + role + ")";
  }

}
