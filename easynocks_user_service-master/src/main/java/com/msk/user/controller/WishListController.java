package com.msk.user.controller;

import com.easynoks.database.dto.request.AddWishListRequestDto;
import com.msk.user.service.WishListService;
import com.msk.user.utility.JwtUtils;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * This Is a Wish List Controller.
 *
 * @author Kousik Manik
 */
@RestController
@RequestMapping("/api/v1/wish-list")
public class WishListController {

  @Autowired
  private WishListService wishListService;

  @Autowired
  private JwtUtils jwtUtils;

  @PostMapping("/add")
  public ResponseEntity<?> addToWishList(@Valid @RequestBody AddWishListRequestDto dto) {
    return wishListService.addToWishList(dto, jwtUtils.extractJwtPayload());
  }

  @GetMapping("/get")
  public ResponseEntity<?> getWishList(@RequestParam Integer pageNo, @RequestParam Integer pageSize) {
    return wishListService.getWishList(jwtUtils.extractJwtPayload(), pageNo, pageSize);
  }

  @PutMapping("/remove")
  public ResponseEntity<?> removeWishList(@Valid @RequestParam
                                          @NotNull(message = "wishListId cannot be null") Long wishListId) {
    return wishListService.removeWishList(jwtUtils.extractJwtPayload(), wishListId);
  }

}
