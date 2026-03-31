package com.msk.user.controller;

import com.msk.user.service.UserSubCategoryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * This is a user sub category controller class.
 *
 * @author Kousik Manik
 */
@RestController
@RequestMapping("/api/v1/user/sub/category")
public class UserSubCategoryController {

  @Autowired
  private UserSubCategoryService userSubCategoryService;

  @PostMapping("/save")
  public ResponseEntity<?> createUserSubCategory(@Valid @RequestParam(name = "subCategoryName")
                                                 @NotNull(message = "subCategoryName cannot be null")
                                                 @NotBlank(message = "subCategoryName cannot be blank")
                                                 @NotEmpty(message = "subCategoryName cannot be empty")
                                                 String subCategoryName,
                                                 @Valid @RequestParam(name = "userCategoryId")
                                                 @NotNull(message = "userCategoryId cannot be null")
                                                 Long userCategoryId) {
    return userSubCategoryService.createUserSubCategory(subCategoryName, userCategoryId);
  }

  @GetMapping("/getAll/Active")
  public ResponseEntity<?> getAllActiveSubCategory(@Valid @RequestParam(name = "userCategoryId")
                                                   @NotNull(message = "userCategoryId cannot be null")
                                                   Long userCategoryId) {
    return userSubCategoryService.getAllActiveSubCategory(userCategoryId);
  }

  @GetMapping("/getAll/DeActive")
  public ResponseEntity<?> getAllDeActiveSubCategory(@Valid @RequestParam(name = "userCategoryId")
                                                     @NotNull(message = "userCategoryId cannot be null")
                                                     Long userCategoryId) {
    return userSubCategoryService.getAllDeActiveSubCategory(userCategoryId);
  }

  @PutMapping("/active-or-deActive")
  public ResponseEntity<?> activeOrDeActiveSubCategory(@Valid @RequestParam(name = "subCategoryId")
                                                       @NotNull(message = "subCategoryId cannot be null")
                                                       Long subCategoryId,
                                                       @Valid @RequestParam(name = "active")
                                                       @NotNull(message = "active cannot be null") boolean active) {
    return userSubCategoryService.activeOrDeActiveSubCategory(subCategoryId, active);
  }

  @GetMapping("/valid-or-not")
  public boolean subCategoryValidOrNot(@RequestParam(name = "subCategoryIds") List<Long> subCategoryId) {
    return userSubCategoryService.subCategoryValidOrNot(subCategoryId);
  }

}
