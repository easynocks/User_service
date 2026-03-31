package com.msk.user.converter;

import com.easynoks.database.dto.jwt.JwtPayloadDto;
import com.easynoks.database.dto.response.UserProfileResponseDto;
import com.easynoks.database.enums.UserStatus;
import com.easynoks.database.model.profile.UserProfile;
import com.easynoks.database.utility.ImageUploadUtility;
import java.util.Base64;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * This is a user profile details converter class.
 *
 * @author Kousik Manik
 */
@Component
public class UserProfileDetailsConverter {

  @Autowired
  private ImageUploadUtility imageUploadUtility;

  private static final Logger logger = LoggerFactory.getLogger(UserProfileDetailsConverter.class);

  /**
   * This is a converter method for user profile response dto.
   *
   * @param jwtPayloadDto @{@link JwtPayloadDto}
   * @param userProfile @{@link UserProfile}
   * @return @{@link UserProfileResponseDto}
   */
  public UserProfileResponseDto makeUserProfileResponseDto(JwtPayloadDto jwtPayloadDto, UserProfile userProfile) {
    UserProfileResponseDto userProfileResponseDto = new UserProfileResponseDto();
    userProfileResponseDto.setId(Long.valueOf(jwtPayloadDto.getUserId()));
    userProfileResponseDto.setUserUuid(jwtPayloadDto.getUserUuid());
    userProfileResponseDto.setFullName(userProfile.getFullName());
    try {
      byte[] profileImage = imageUploadUtility.get(userProfile.getProfilePhoto());
      userProfileResponseDto.setProfilePhoto(Base64.getEncoder().encodeToString(profileImage));
    } catch (Exception e) {
      logger.error("Error In get Image Profile Photo = {}", e.getMessage());
    }

    try {
      byte[] coverPhoto = imageUploadUtility.get(userProfile.getCoverPhoto());
      userProfileResponseDto.setCoverPhoto(Base64.getEncoder().encodeToString(coverPhoto));
    } catch (Exception e) {
      logger.error("Error In get Image Cover Photo = {}", e.getMessage());
    }

    userProfileResponseDto.setAbout(userProfile.getAbout());
    userProfileResponseDto.setExpertAbout(userProfile.getExpertAbout());
    userProfileResponseDto.setProfessionalHeading(userProfile.getProfessionalHeading());
    userProfileResponseDto.setRatingAvg(userProfile.getRatingAvg());
    userProfileResponseDto.setRatingCount(userProfile.getRatingCount());
    userProfileResponseDto.setExperienceYears(userProfile.getExperienceYears());
    userProfileResponseDto.setWorkerCount(userProfile.getWorkerCount());
    userProfileResponseDto.setFullAddress(userProfile.getFullAddress());
    userProfileResponseDto.setCity(userProfile.getCity());
    userProfileResponseDto.setState(userProfile.getState());
    userProfileResponseDto.setCountry(userProfile.getCountry());
    userProfileResponseDto.setPostalCode(userProfile.getPostalCode());
    userProfileResponseDto.setLatitude(userProfile.getLatitude());
    userProfileResponseDto.setLongitude(userProfile.getLongitude());
    userProfileResponseDto.setContactPerson(userProfile.getContactPerson());
    userProfileResponseDto.setEmail(jwtPayloadDto.getEmailId());
    userProfileResponseDto.setMobileNumber(jwtPayloadDto.getMobileNumber());
    userProfileResponseDto.setRole(jwtPayloadDto.getRole());
    userProfileResponseDto.setLanguage(jwtPayloadDto.getLanguage());
    userProfileResponseDto.setIsPhoneVerified(jwtPayloadDto.isPhoneVerified());
    String status = jwtPayloadDto.getStatus();
    try {
      if (status != null) {
        userProfileResponseDto.setStatus(UserStatus.valueOf(status));
      } else {
        logger.warn(
            "User status missing in JWT | userId={}",
            jwtPayloadDto.getUserId()
        );
        userProfileResponseDto.setStatus(UserStatus.ACTIVE);
      }
    } catch (IllegalArgumentException ex) {
      logger.error(
          "Invalid user status in JWT | userId={} | status={}",
          jwtPayloadDto.getUserId(),
          status
      );
      userProfileResponseDto.setStatus(UserStatus.ACTIVE);
    }

    return userProfileResponseDto;
  }

}
