package com.msk.user.controller;

import com.easynoks.database.dto.request.AddNewUserReviewRequestDto;
import com.easynoks.database.dto.request.GetUserReviewRequestDto;
import com.msk.user.service.UserReviewService;
import com.msk.user.utility.JwtUtils;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * This Is A user Review Controller Class.
 *
 * @author Kousik Manik
 */
@RestController
@RequestMapping("/api/v1/user-review")
public class UserReviewController {

  @Autowired
  private UserReviewService userReviewService;

  @Autowired
  private JwtUtils jwtUtils;

  @PostMapping("/add")
  public ResponseEntity<?> addUserReview(@Valid @RequestBody AddNewUserReviewRequestDto dto) {
    return userReviewService.addUserReview(dto, jwtUtils.extractJwtPayload());
  }

  @PostMapping("/all")
  public ResponseEntity<?> getUserProfileReview(@Valid @RequestBody GetUserReviewRequestDto dto) {
    return userReviewService.getUserProfileReview(dto, jwtUtils.extractJwtPayload());
  }

  @PutMapping("/edit")
  public ResponseEntity<?> editUserProfileReview(@RequestParam Long reviewId, @RequestParam String comment,
                                                 @RequestParam Integer rating) {
    return userReviewService.editUserProfileReview(reviewId, comment, rating);
  }

}
