package com.msk.user.service;

import com.easynoks.database.dto.jwt.JwtPayloadDto;
import com.easynoks.database.dto.request.AddWishListRequestDto;
import org.springframework.http.ResponseEntity;

/**
 * This Is A Wish List Service.
 *
 * @author Kousik Manik
 */
public interface WishListService {

  public ResponseEntity<?> addToWishList(AddWishListRequestDto dto, JwtPayloadDto jwtPayloadDto);

  public ResponseEntity<?> getWishList(JwtPayloadDto jwtPayloadDto, Integer pageNo, Integer pageSize);

  public ResponseEntity<?> removeWishList(JwtPayloadDto jwtPayloadDto, Long wishListId);

}
