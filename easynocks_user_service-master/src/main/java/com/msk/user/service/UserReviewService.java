package com.msk.user.service;

import com.easynoks.database.dto.jwt.JwtPayloadDto;
import com.easynoks.database.dto.request.AddNewUserReviewRequestDto;
import com.easynoks.database.dto.request.GetUserReviewRequestDto;
import org.springframework.http.ResponseEntity;

/**
 * This Is A user review Service Class.
 *
 * @author Kousik Manik
 */
public interface UserReviewService {

  public ResponseEntity<?> addUserReview(AddNewUserReviewRequestDto dto, JwtPayloadDto jwtPayloadDto);

  public ResponseEntity<?> getUserProfileReview(GetUserReviewRequestDto dto, JwtPayloadDto jwtPayloadDto);

  public ResponseEntity<?> editUserProfileReview(Long reviewId, String comment, Integer rating);

}
