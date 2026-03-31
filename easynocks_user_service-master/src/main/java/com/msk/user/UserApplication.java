package com.msk.user;

import com.easynoks.database.constant.PackageNameConstant;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Main Start Point This Application.
 *
 * @author Kousik Manik
 */
@SpringBootApplication(scanBasePackages = {
    PackageNameConstant.DATABASE_PACKAGE_NAME,
    PackageNameConstant.USER_SERVICE_PACKAGE_NAME
})
@EnableScheduling
public class UserApplication {

  public static void main(String[] args) {
    SpringApplication.run(UserApplication.class, args);
  }

}
