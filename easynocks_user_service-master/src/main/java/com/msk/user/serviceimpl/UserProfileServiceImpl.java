package com.msk.user.serviceimpl;

import com.easynoks.database.constant.Literal;
import com.easynoks.database.constant.RegexConstant;
import com.easynoks.database.dto.jwt.JwtPayloadDto;
import com.easynoks.database.dto.request.EditUserProfileRequestDto;
import com.easynoks.database.dto.request.UserUpdateSkillRequestDto;
import com.easynoks.database.dto.response.UserLocationDto;
import com.easynoks.database.dto.response.UserProfileResponseDto;
import com.easynoks.database.dto.response.UserSkillDetailsResponseDto;
import com.easynoks.database.model.Users;
import com.easynoks.database.model.auth.User;
import com.easynoks.database.model.common.Skill;
import com.easynoks.database.model.mongo.ProviderStats;
import com.easynoks.database.model.profile.UserProfile;
import com.easynoks.database.model.profile.WorkerSkill;
import com.easynoks.database.repository.SkillRepository;
import com.easynoks.database.repository.UserProfileRepository;
import com.easynoks.database.repository.UserRepository;
import com.easynoks.database.repository.WorkerSkillRepository;
import com.easynoks.database.repository.mongoRepo.ProviderStatsRepo;
import com.easynoks.database.utility.CompressImageUtility;
import com.easynoks.database.utility.DbUtility;
import com.easynoks.database.utility.ImageUploadUtility;
import com.easynoks.database.utility.ImageValidator;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.msk.user.converter.UserProfileDetailsConverter;
import com.msk.user.response.BaseResponse;
import com.msk.user.service.UserProfileService;
import com.msk.user.utility.StringUtils;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * This is a user profile service implementation class.
 *
 * @author Kousik Manik
 */
@Service
public class UserProfileServiceImpl implements UserProfileService {

  @Value("${image.size.compression}")
  private float imageCompressionSize;

  @Autowired
  private UserRepository userRepository;

  @Autowired
  private UserProfileRepository userProfileRepository;

  @Autowired
  private SkillRepository skillRepository;

  @Autowired
  private WorkerSkillRepository workerSkillRepository;

  @Autowired
  private UserProfileDetailsConverter userProfileDetailsConverter;

  @Autowired
  private ProviderStatsRepo providerStatsRepo;

  @Autowired
  private EntityManager entityManager;

  @Autowired
  private BaseResponse baseResponse;

  @Autowired
  private ObjectMapper objectMapper;

  @Autowired
  private PasswordEncoder passwordEncoder;

  @Autowired
  private ImageValidator imageValidator;

  @Autowired
  private ImageUploadUtility imageUploadUtility;

  @Autowired
  private CompressImageUtility compressImageUtility;

  @Autowired
  private NamedParameterJdbcTemplate namedParameterJdbcTemplate;

  private static final Logger logger = LoggerFactory.getLogger(UserProfileServiceImpl.class);

  /**
   * Retrieves the user profile associated with the given JWT payload.
   *
   * <p>This method performs the following steps:
   * <ul>
   *   <li>Extracts the user ID from the JWT payload.</li>
   *   <li>Validates whether the user exists in the database.</li>
   *   <li>Converts the {@link Users} entity to a {@link UserProfileResponseDto}.</li>
   *   <li>Returns a standardized response with user details if found.</li>
   * </ul>
   *
   * <p><strong>Note:</strong> This method does not log sensitive user data such as passwords.</p>
   *
   * @param httpServletRequest the HTTP request context (not used in this implementation)
   * @param jwtPayloadDto      the JWT payload containing the user ID
   * @return a {@link ResponseEntity} containing either the user's profile details,
   *     or an appropriate error response if the user is not found or an exception occurs
   */
  @Override
  public ResponseEntity<?> getUserProfile(HttpServletRequest httpServletRequest, JwtPayloadDto jwtPayloadDto) {
    final Long userId = Long.valueOf(jwtPayloadDto.getUserId());

    logger.info("Fetching user profile for userId={}", userId);

    try {
      // Step 1: Retrieve user by ID
      Optional<UserProfile> optionalUserProfile = userProfileRepository.findByUserId(userId);


      if (optionalUserProfile.isEmpty()) {
        logger.warn("User Profile not found for userId={}", userId);
        return baseResponse.errorResponse(
            HttpStatus.BAD_REQUEST,
            "User Profile not found. Please ensure your User Profile account exists."
        );
      }

      UserProfileResponseDto profileDto = userProfileDetailsConverter.makeUserProfileResponseDto(jwtPayloadDto,
          optionalUserProfile.get());

      logger.info("User profile retrieved successfully for userId={}", userId);

      return baseResponse.successResponse(
          "User profile fetched successfully.",
          profileDto
      );

    } catch (NumberFormatException ex) {
      logger.error("Invalid userId format. userId={}, error={}", userId, ex.getMessage(), ex);
      return baseResponse.errorResponse(
          HttpStatus.BAD_REQUEST,
          "Invalid user ID format."
      );
    } catch (Exception ex) {
      logger.error("Error retrieving user profile. userId={}, error={}", userId, ex.getMessage(), ex);
      return baseResponse.errorResponse(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "An unexpected error occurred while fetching the user profile. Please try again later."
      );
    }
  }

  /**
   * Updates the user's profile details such as full name and geolocation.
   *
   * <p>This method performs the following actions:
   * <ul>
   *   <li>Retrieves the user by their ID from the JWT payload.</li>
   *   <li>Validates if the user exists in the database.</li>
   *   <li>Safely parses geolocation headers if provided.</li>
   *   <li>Updates the user's profile information and location.</li>
   *   <li>Returns a success or error response depending on the outcome.</li>
   * </ul>
   *
   * <p><strong>Note:</strong> This method avoids logging sensitive data.</p>
   *
   * @param dto the request DTO containing updated profile data
   * @param request the incoming HTTP servlet request containing optional location headers
   * @param jwtPayloadDto the decoded JWT payload containing the user ID
   * @return a {@link ResponseEntity} with a success message or appropriate error response
   */
  @Override
  @Transactional
  public ResponseEntity<?> editUserProfile(
      EditUserProfileRequestDto dto,
      HttpServletRequest request,
      JwtPayloadDto jwtPayloadDto
  ) {

    final Long userId = Long.valueOf(jwtPayloadDto.getUserId());
    final String latHeader = request.getHeader(Literal.X_Latitude);
    final String lonHeader = request.getHeader(Literal.X_Longitude);

    logger.info("Initiating user profile update | userId={}", userId);

    try {
      /* ================= USER PROFILE VALIDATION ================= */

      if (!userProfileRepository.existsByUserId(userId)) {
        logger.warn("User profile not found | userId={}", userId);
        return baseResponse.errorResponse(
            HttpStatus.BAD_REQUEST,
            "User profile not found"
        );
      }

      /* ================= USER TABLE UPDATE ================= */

      boolean userUpdated = Literal.FALSE;
      StringBuilder userJpql = new StringBuilder("UPDATE User u SET ");
      Map<String, Object> userParams = new HashMap<>();

      if (StringUtils.isNotNullAndNotEmpty(dto.getEmail())) {

        if (!Pattern.compile(RegexConstant.EMAIL_REGEX)
            .matcher(dto.getEmail())
            .matches()) {

          logger.warn("Invalid email format | userId={}, email={}",
              userId, dto.getEmail());

          return baseResponse.errorResponse(
              HttpStatus.BAD_REQUEST,
              "Please provide a valid email address"
          );
        }

        userJpql.append("u.email = :email");
        userParams.put("email", dto.getEmail());
        userUpdated = Literal.TRUE;
      }

      if (StringUtils.isNotNullAndNotEmpty(dto.getFullName())) {
        if (userUpdated) {
          userJpql.append(", ");
        }
        userJpql.append("u.fullName = :fullName");
        userParams.put("fullName", dto.getFullName());
        userUpdated = Literal.TRUE;
      }

      if (userUpdated) {
        userJpql.append(" WHERE u.id = :userId");
        userParams.put("userId", userId);

        Query userQuery = entityManager.createQuery(userJpql.toString());
        userParams.forEach(userQuery::setParameter);

        int rows = userQuery.executeUpdate();
        logger.info("User table updated | userId={}, rows={}", userId, rows);

        // IMPORTANT: avoid stale persistence context
        entityManager.clear();
      }

      /* ================= GEO LOCATION ================= */

      Double latitude = null;
      Double longitude = null;

      try {
        if (latHeader != null && lonHeader != null) {
          latitude = Double.parseDouble(latHeader);
          longitude = Double.parseDouble(lonHeader);
        }
      } catch (NumberFormatException ex) {
        logger.warn(
            "Invalid geo headers | userId={}, lat={}, lon={}",
            userId, latHeader, lonHeader
        );
      }

      /* ================= USER PROFILE UPDATE ================= */

      long currTime = DbUtility.getCurrentMilli();
      Date updatedAt = DbUtility.getISODateTimeFromMS(currTime);

      StringBuilder profileJpql = new StringBuilder(
          "UPDATE UserProfile up SET up.updatedAt = :updatedAt, up.updatedAtMs = :updatedAtMs"
      );

      Map<String, Object> params = new HashMap<>();
      params.put("updatedAt", updatedAt);
      params.put("updatedAtMs", currTime);

      if (StringUtils.isNotNullAndNotEmpty(dto.getFullName())) {
        profileJpql.append(", up.fullName = :fullName");
        params.put("fullName", dto.getFullName());
      }

      if (StringUtils.isNotNullAndNotEmpty(dto.getAbout())) {
        profileJpql.append(", up.about = :about");
        params.put("about", dto.getAbout());
      }

      if (StringUtils.isNotNullAndNotEmpty(dto.getExpertAbout())) {
        profileJpql.append(", up.expertAbout = :expertAbout");
        params.put("expertAbout", dto.getExpertAbout());
      }

      if (StringUtils.isNotNullAndNotEmpty(dto.getCoverPhoto())) {
        byte[] imageBytes = Base64.getDecoder().decode(dto.getCoverPhoto());
        String contentType = imageValidator.getImageContentType(imageBytes);
        if (contentType == null) {
          logger.warn("Unsupported image cover photo format for userId: {}", userId);
          return baseResponse.errorResponse(HttpStatus.BAD_REQUEST, "Only JPEG and PNG images are allowed");
        }
        String coverPicPath = null;
        if (contentType.equals(Literal.contentType_jpeg)) {
          coverPicPath = imageUploadUtility.upload(compressImageUtility.compressSingleImage(imageBytes,
                  Literal.jpeg, imageCompressionSize),
              Literal.PROFILE_COVER_PHOTO_UPLOAD_BASE_PATH + Literal.UNDER_SCORE + userId,
              Literal.COVER_PHOTO_END_PATH_JPEG);
        } else if (contentType.equals(Literal.contentType_png)) {
          coverPicPath = imageUploadUtility.upload(compressImageUtility.compressSingleImage(imageBytes,
                  Literal.png, imageCompressionSize),
              Literal.PROFILE_COVER_PHOTO_UPLOAD_BASE_PATH + Literal.UNDER_SCORE + userId,
              Literal.COVER_PHOTO_END_PATH_PNG);
        }
        profileJpql.append(", up.coverPhoto = :coverPhoto");
        params.put("coverPhoto", coverPicPath);
      }

      if (StringUtils.isNotNullAndNotEmpty(dto.getProfessionalHeading())) {
        profileJpql.append(", up.professionalHeading = :professionalHeading");
        params.put("professionalHeading", dto.getProfessionalHeading());
      }

      if (StringUtils.isNotNullAndNotEmpty(dto.getProfileImage())) {
        byte[] imageBytes = Base64.getDecoder().decode(dto.getProfileImage());
        String contentType = imageValidator.getImageContentType(imageBytes);
        if (contentType == null) {
          logger.warn("Unsupported image format for userId: {}", userId);
          return baseResponse.errorResponse(HttpStatus.BAD_REQUEST, "Only JPEG and PNG images are allowed");
        }
        String profilePicPath = null;
        if (contentType.equals(Literal.contentType_jpeg)) {
          profilePicPath = imageUploadUtility.upload(compressImageUtility.compressSingleImage(imageBytes,
                  Literal.jpeg, imageCompressionSize),
              Literal.PROFILE_IMAGE_UPLOAD_BASE_PATH + Literal.UNDER_SCORE + userId,
              Literal.PROFILE_IMAGE_END_PATH_JPEG);
        } else if (contentType.equals(Literal.contentType_png)) {
          profilePicPath = imageUploadUtility.upload(compressImageUtility.compressSingleImage(imageBytes,
                  Literal.png, imageCompressionSize),
              Literal.PROFILE_IMAGE_UPLOAD_BASE_PATH + Literal.UNDER_SCORE + userId,
              Literal.PROFILE_IMAGE_END_PATH_PNG);
        }
        profileJpql.append(", up.profilePhoto = :profilePhoto");
        params.put("profilePhoto", profilePicPath);
      }

      if (dto.getExperienceYears() != null) {
        profileJpql.append(", up.experienceYears = :experienceYears");
        params.put("experienceYears", dto.getExperienceYears());
      }

      if (dto.getWorkerCount() != null) {
        profileJpql.append(", up.workerCount = :workerCount");
        params.put("workerCount", dto.getWorkerCount());
      }

      if (StringUtils.isNotNullAndNotEmpty(dto.getPostalCode())) {
        if (dto.getPostalCode().length() != Literal.SIX_VALUE) {
          return baseResponse.errorResponse(
              HttpStatus.BAD_REQUEST,
              "Invalid postal code"
          );
        }
        profileJpql.append(", up.postalCode = :postalCode");
        params.put("postalCode", dto.getPostalCode());
      }

      if (StringUtils.isNotNullAndNotEmpty(dto.getFullAddress())) {
        profileJpql.append(", up.fullAddress = :fullAddress");
        params.put("fullAddress", dto.getFullAddress());
      }

      if (StringUtils.isNotNullAndNotEmpty(dto.getCity())) {
        profileJpql.append(", up.city = :city");
        params.put("city", dto.getCity());
      }

      if (StringUtils.isNotNullAndNotEmpty(dto.getState())) {
        profileJpql.append(", up.state = :state");
        params.put("state", dto.getState());
      }

      if (StringUtils.isNotNullAndNotEmpty(dto.getCountry())) {
        profileJpql.append(", up.country = :country");
        params.put("country", dto.getCountry());
      }

      if (StringUtils.isNotNullAndNotEmpty(dto.getContactPerson())) {
        profileJpql.append(", up.contactPerson = :contactPerson");
        params.put("contactPerson", dto.getContactPerson());
      }

      if (latitude != null && longitude != null) {
        profileJpql.append(", up.latitude = :latitude, up.longitude = :longitude");
        params.put("latitude", latitude);
        params.put("longitude", longitude);
      }

      profileJpql.append(" WHERE up.userId = :userId");
      params.put("userId", userId);

      Query profileQuery = entityManager.createQuery(profileJpql.toString());
      params.forEach(profileQuery::setParameter);

      int profileRows = profileQuery.executeUpdate();
      logger.info("User profile updated | userId={}, rows={}", userId, profileRows);

      return baseResponse.successResponse("User profile updated successfully");

    } catch (Exception ex) {
      logger.error("User profile update failed | userId={}", userId, ex);
      return baseResponse.errorResponse(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Unable to update profile at this time"
      );
    }
  }

  /**
   * Updates the skills associated with a user.
   * This method synchronizes the user's skills based on the provided skill list.
   * Existing skills that are not present in the request are removed.
   * New skills that are not already associated with the user are added.
   * Skills that already exist remain unchanged.
   * The operation is executed within a transaction to ensure data consistency.
   *
   * @param dto request object containing the list of skill IDs
   * @param request HTTP servlet request
   * @param jwtPayloadDto authenticated user payload
   * @return response entity indicating success or failure
   */
  @Override
  @Transactional
  public ResponseEntity<?> updateUserSkills(UserUpdateSkillRequestDto dto,
                                            HttpServletRequest request,
                                            JwtPayloadDto jwtPayloadDto) {

    final Long userId = Long.valueOf(jwtPayloadDto.getUserId());
    logger.info("Skill update request received for userId={}", userId);

    try {

      if (dto.getSkillIds() == null || dto.getSkillIds().isEmpty()) {
        logger.warn("Empty skill list provided for userId={}", userId);
        return baseResponse.errorResponse(
            HttpStatus.BAD_REQUEST,
            "Skill list cannot be empty"
        );
      }

      // 1️⃣ Validate skills exist
      List<Skill> validSkills = skillRepository.findAllById(dto.getSkillIds());
      if (validSkills.size() != dto.getSkillIds().size()) {
        logger.warn(
            "Invalid skill IDs detected for userId={}, requested={}, valid={}",
            userId, dto.getSkillIds().size(), validSkills.size()
        );
        return baseResponse.errorResponse(
            HttpStatus.BAD_REQUEST,
            "One or more provided skill IDs are invalid"
        );
      }

      // 2️⃣ Fetch existing worker skills
      List<WorkerSkill> existingSkills =
          workerSkillRepository.findByUserId(userId);

      Set<Long> existingSkillIds = existingSkills.stream()
          .map(WorkerSkill::getSkillId)
          .collect(Collectors.toSet());

      Set<Long> incomingSkillIds = new HashSet<>(dto.getSkillIds());

      // 3️⃣ Skills to delete
      Set<Long> skillsToRemove = new HashSet<>(existingSkillIds);
      skillsToRemove.removeAll(incomingSkillIds);

      // 4️⃣ Skills to add
      Set<Long> skillsToAdd = new HashSet<>(incomingSkillIds);
      skillsToAdd.removeAll(existingSkillIds);

      logger.debug(
          "Skill diff for userId={} → add={}, remove={}",
          userId, skillsToAdd, skillsToRemove
      );

      // 5️⃣ Batch delete
      if (!skillsToRemove.isEmpty()) {
        workerSkillRepository.deleteByUserIdAndSkillIdIn(userId, skillsToRemove);
        logger.info(
            "Removed {} skills for userId={}",
            skillsToRemove.size(), userId
        );
      }

      // 6️⃣ Batch insert
      if (!skillsToAdd.isEmpty()) {
        List<WorkerSkill> newSkills = skillsToAdd.stream()
            .map(skillId -> {
              WorkerSkill ws = new WorkerSkill();
              ws.setUserId(userId);
              ws.setSkillId(skillId);
              return ws;
            })
            .collect(Collectors.toList());

        workerSkillRepository.saveAll(newSkills);
        logger.info(
            "Added {} new skills for userId={}",
            newSkills.size(), userId
        );
      }

      logger.info("Skill update completed successfully for userId={}", userId);

      return baseResponse.successResponse(
          "User skills updated successfully"
      );

    } catch (Exception ex) {
      logger.error(
          "Error while updating skills for userId={}, error={}",
          userId, ex.getMessage(), ex
      );

      return baseResponse.errorResponse(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "An unexpected error occurred while updating skills"
      );
    }
  }

  /**
   * Fetch all skills associated with the logged-in user.
   *
   * @param jwtPayloadDto authenticated user payload
   * @return list of user skills
   */
  @Override
  public ResponseEntity<?> getAllUserSkills(JwtPayloadDto jwtPayloadDto) {

    final Long userId = Long.valueOf(jwtPayloadDto.getUserId());
    logger.info("Fetching skills for userId={}", userId);

    try {

      List<Object[]> result = workerSkillRepository.findSkillsNative(userId);

      List<UserSkillDetailsResponseDto> response =
          new ArrayList<>(result.size());

      for (Object[] row : result) {
        UserSkillDetailsResponseDto dto = new UserSkillDetailsResponseDto();
        dto.setName((String) row[Literal.ZERO_VALUE]);
        dto.setIsActive((Boolean) row[Literal.ONE_VALUE]);
        dto.setSkillId(((Number) row[Literal.TWO_VALUE]).longValue());
        response.add(dto);
      }

      logger.info(
          "Fetched {} skills for userId={}",
          response.size(), userId
      );

      return baseResponse.successResponse(response);

    } catch (Exception ex) {
      logger.error(
          "Failed to fetch skills for userId={}, error={}",
          userId, ex.getMessage(), ex
      );

      return baseResponse.errorResponse(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Failed to fetch user skills. Please try again later"
      );
    }
  }

  /**
   * Fetches the complete user profile details using the given user ID.
   *
   * <p>This method:
   * <ul>
   *   <li>Validates whether the user exists</li>
   *   <li>Fetches the associated user profile</li>
   *   <li>Builds JWT payload information</li>
   *   <li>Returns a consolidated user profile response</li>
   * </ul>
   *
   * @param userId the unique identifier of the user
   * @return {@link ResponseEntity} containing user profile details or an error response
   */
  @Override
  public ResponseEntity<?> getUserProfileById(Long userId) {

    logger.info("Request received to fetch user profile. userId={}", userId);

    try {
      // Fetch user
      Optional<User> optionalUser = userRepository.findById(userId);
      if (optionalUser.isEmpty()) {
        logger.warn("User not found. userId={}", userId);
        return baseResponse.errorResponse(
            HttpStatus.BAD_REQUEST,
            "User not found for the given user ID."
        );
      }

      User user = optionalUser.get();

      // Build JWT payload DTO
      JwtPayloadDto jwtPayloadDto = new JwtPayloadDto();
      jwtPayloadDto.setFullName(user.getFullName());
      jwtPayloadDto.setUserId(String.valueOf(user.getId()));
      jwtPayloadDto.setUserUuid(user.getUserUuid());
      jwtPayloadDto.setLanguage(user.getLanguage());
      jwtPayloadDto.setEmailId(user.getEmail());
      jwtPayloadDto.setMobileNumber(user.getPhone());
      jwtPayloadDto.setRole(user.getRole().name());
      jwtPayloadDto.setPhoneVerified(user.getIsPhoneVerified());

      // Fetch user profile
      Optional<UserProfile> optionalUserProfile =
          userProfileRepository.findByUserId(userId);

      if (optionalUserProfile.isEmpty()) {
        logger.warn("User profile not found. userId={}", userId);
        return baseResponse.errorResponse(
            HttpStatus.BAD_REQUEST,
            "User profile does not exist for the given user."
        );
      }

      UserProfileResponseDto profileResponse =
          userProfileDetailsConverter.makeUserProfileResponseDto(
              jwtPayloadDto,
              optionalUserProfile.get()
          );

      logger.info("User profile fetched successfully. userId={}", userId);

      return baseResponse.successResponse(
          "User profile fetched successfully.",
          profileResponse
      );

    } catch (Exception ex) {
      logger.error(
          "Unexpected error while fetching user profile. userId={}, error={}",
          userId, ex.getMessage(), ex
      );

      return baseResponse.errorResponse(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Unable to fetch user profile at the moment. Please try again later."
      );
    }
  }

  /**
   * Retrieves all skills associated with the given user ID.
   *
   * <p>This method fetches user skills using a native query and maps
   * the result into {@link UserSkillDetailsResponseDto}.
   *
   * @param userId the unique identifier of the user
   * @return {@link ResponseEntity} containing a list of user skills or an error response
   */
  @Override
  public ResponseEntity<?> getAllUserSkillsByUserId(Long userId) {

    logger.info("Request received to fetch user skills. userId={}", userId);

    try {
      List<Object[]> result = workerSkillRepository.findSkillsNative(userId);

      if (result.isEmpty()) {
        logger.info("No skills found for userId={}", userId);
        return baseResponse.successResponse(
            "No skills found for the given user.",
            List.of()
        );
      }

      List<UserSkillDetailsResponseDto> response = new ArrayList<>(result.size());

      for (Object[] row : result) {
        UserSkillDetailsResponseDto dto = new UserSkillDetailsResponseDto();
        dto.setName((String) row[Literal.ZERO_VALUE]);
        dto.setIsActive((Boolean) row[Literal.ONE_VALUE]);
        dto.setSkillId(((Number) row[Literal.TWO_VALUE]).longValue());
        response.add(dto);
      }

      logger.info(
          "Successfully fetched {} skills for userId={}",
          response.size(), userId
      );

      return baseResponse.successResponse(
          "User skills fetched successfully.",
          response
      );

    } catch (Exception ex) {
      logger.error(
          "Error occurred while fetching skills. userId={}, error={}",
          userId, ex.getMessage(), ex
      );

      return baseResponse.errorResponse(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Unable to fetch user skills at the moment. Please try again later."
      );
    }
  }

  /**
   * Service implementation for retrieving provider (expert) statistics.
   */
  @Override
  public ResponseEntity<?> getStatsAsAnExpert(JwtPayloadDto jwtPayloadDto) {
    try {
      Long userId = Long.valueOf(jwtPayloadDto.getUserId());
      logger.info("Fetching stats for expert with userId={}", userId);

      Optional<ProviderStats> optionalProviderStats = providerStatsRepo.findById(userId);

      if (optionalProviderStats.isEmpty()) {
        logger.info("No existing stats found for userId={}, initializing new stats", userId);

        long nowMs = DbUtility.getCurrentMilli();

        ProviderStats providerStats = new ProviderStats();
        providerStats.setProviderId(userId);
        providerStats.setTotalBids(0L);
        providerStats.setTotalBidAccepted(0L);
        providerStats.setTotalComplete(0L);
        providerStats.setUpdatedAtMs(nowMs);
        providerStats.setUpdatedAt(DbUtility.getISODateTimeFromMS(nowMs));

        providerStatsRepo.save(providerStats);

        logger.info("Successfully created default stats for userId={}", userId);
        return baseResponse.successResponse(
            "Expert stats initialized successfully",
            providerStats
        );
      }

      logger.info("Successfully retrieved stats for userId={}", userId);
      return baseResponse.successResponse(
          "Expert stats fetched successfully",
          optionalProviderStats.get()
      );

    } catch (Exception e) {
      logger.error("Error occurred while fetching expert stats", e);
      return baseResponse.errorResponse(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Failed to fetch expert stats. Please try again later."
      );
    }
  }

  /**
   * Updates all user locations in batches of 1000 records.
   * This method divides the incoming list into smaller chunks for performance.
   * Each batch is updated using a single bulk SQL query for efficiency.
   * If the list is null or empty, the method returns immediately.
   *
   * @param list list of UserLocationDto objects containing userId and coordinates
   */
  @Transactional
  public void updateAllUserLocations(List<UserLocationDto> list) {
    if (list == null || list.isEmpty()) {
      return;
    }

    @SuppressWarnings("checkstyle:AbbreviationAsWordInName")
    final int BATCH_SIZE = 1000;

    for (int start = 0; start < list.size(); start += BATCH_SIZE) {
      int end = Math.min(start + BATCH_SIZE, list.size());
      List<UserLocationDto> batch = list.subList(start, end);
      updateBatch(batch);
    }
  }

  /**
   * Performs the actual batch update query for a list of users.
   * Builds a single SQL query using CASE statements to update multiple rows at once:
   * - latitude
   * - longitude
   * - updated_at timestamp fields
   * This method uses NamedParameterJdbcTemplate to bind values safely.
   *
   * @param batch list of user coordinates to update in the database (max size 1000)
   */
  private void updateBatch(List<UserLocationDto> batch) {
    final long now = System.currentTimeMillis();

    StringBuilder sql = new StringBuilder("UPDATE users SET latitude = CASE user_uuid ");
    Map<String, Object> params = new HashMap<>();

    int i = 0;
    for (UserLocationDto r : batch) {
      sql.append("WHEN :id").append(i).append(" THEN :lat").append(i).append(" ");
      params.put("id" + i, r.getUserUuid());
      params.put("lat" + i, r.getLatitude());
      i++;
    }

    sql.append("END, longitude = CASE user_uuid ");
    i = 0;
    for (UserLocationDto r : batch) {
      sql.append("WHEN :id").append(i).append(" THEN :lon").append(i).append(" ");
      params.put("lon" + i, r.getLongitude());
      i++;
    }

    sql.append("END, updated_at_ms = :time, updated_at = NOW() WHERE user_uuid IN (");

    for (int j = 0; j < batch.size(); j++) {
      sql.append(":id").append(j);
      if (j < batch.size() - 1) {
        sql.append(",");
      }
    }
    sql.append(")");
    params.put("time", now);

    namedParameterJdbcTemplate.update(sql.toString(), params);
  }

}
