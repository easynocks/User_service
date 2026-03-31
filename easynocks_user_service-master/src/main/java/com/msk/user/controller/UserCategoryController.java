package com.msk.user.controller;

import com.msk.user.service.UserCategoryService;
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
 * This is a user category controller class.
 *
 * @author Kousik Manik
 */
@RestController
@RequestMapping("/api/v1/user/category")
public class UserCategoryController {

  @Autowired
  private UserCategoryService userCategoryService;

  @PostMapping("/save")
  public ResponseEntity<?> createUserCategory(@Valid @RequestParam(name = "categoryName")
                                              @NotNull(message = "categoryName cannot be null")
                                              @NotBlank(message = "categoryName cannot be blank")
                                              @NotEmpty(message = "categoryName cannot be empty") String categoryName) {
    return userCategoryService.createUserCategory(categoryName);
  }

  @GetMapping("/getAll/Active")
  public ResponseEntity<?> getAllActiveCategory() {
    return userCategoryService.getAllActiveCategory();
  }

  @GetMapping("/getAll/DeActive")
  public ResponseEntity<?> getAllDeActiveCategory() {
    return userCategoryService.getAllDeActiveCategory();
  }

  @PutMapping("/active-or-deActive")
  public ResponseEntity<?> activeOrDeActiveCategory(@Valid @RequestParam(name = "categoryName")
                                                    @NotNull(message = "categoryName cannot be null")
                                                    @NotBlank(message = "categoryName cannot be blank")
                                                    @NotEmpty(message = "categoryName cannot be empty")
                                                    String categoryName,
                                                    @Valid @RequestParam(name = "active")
                                                    @NotNull(message = "active cannot be null") boolean active) {
    return userCategoryService.activeOrDeActiveCategory(categoryName, active);
  }

  @GetMapping("/valid-or-not")
  public boolean categoryValidOrNot(@RequestParam(name = "categoryIds") List<Long> categoryId) {
    return userCategoryService.categoryValidOrNot(categoryId);
  }

}
