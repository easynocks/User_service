package com.msk.user.serviceimpl;

import com.easynoks.database.constant.Literal;
import com.easynoks.database.dto.jwt.JwtPayloadDto;
import com.easynoks.database.dto.request.AddNewUserReviewRequestDto;
import com.easynoks.database.dto.request.GetUserReviewRequestDto;
import com.easynoks.database.enums.JobStatus;
import com.easynoks.database.enums.ReviewContext;
import com.easynoks.database.enums.UserRole;
import com.easynoks.database.model.profile.UserReview;
import com.easynoks.database.repository.UserRepository;
import com.easynoks.database.repository.UserReviewRepository;
import com.easynoks.database.repository.mongoTemplateRepo.MongoTemplateCommonRepo;
import com.easynoks.database.utility.DbUtility;
import com.msk.user.response.BaseResponse;
import com.msk.user.service.UserReviewService;
import java.util.HashMap;
import java.util.Map;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

/**
 * This Is a User Review Service Implementation Class.
 *
 * @author Kousik Manik
 */
@Service
public class UserReviewServiceImpl implements UserReviewService {

  @Autowired
  private UserRepository userRepository;

  @Autowired
  private UserReviewRepository userReviewRepository;

  @Autowired
  private MongoTemplateCommonRepo mongoTemplateCommonRepo;

  @Autowired
  private BaseResponse baseResponse;

  private static final Logger logger = LoggerFactory.getLogger(UserReviewServiceImpl.class);


  /**
   * Adds a new user review for a job or marketplace item.
   * This method validates input, prevents duplicate and self-reviews,
   * resolves target details, and safely persists the review.
   *
   * @param dto the review request payload
   * @param jwtPayloadDto authenticated user details
   * @return response entity indicating success or failure
   */
  @Override
  public ResponseEntity<?> addUserReview(
      AddNewUserReviewRequestDto dto,
      JwtPayloadDto jwtPayloadDto
  ) {

    final String methodName = "addUserReview";
    Long reviewerId = Long.valueOf(jwtPayloadDto.getUserId());

    try {
      /* ================= VALIDATE REVIEWEE ================= */
      if (!userRepository.existsById(dto.getRevieweeId())) {
        logger.warn("{} | Reviewee not found | revieweeId={}",
            methodName, dto.getRevieweeId());

        return baseResponse.errorResponse(
            HttpStatus.BAD_REQUEST,
            "Invalid reviewee user"
        );
      }

      /* ================= PREVENT SELF REVIEW ================= */
      if (reviewerId.equals(dto.getRevieweeId())) {
        logger.warn("{} | Self review attempt | userId={}",
            methodName, reviewerId);

        return baseResponse.errorResponse(
            HttpStatus.BAD_REQUEST,
            "You cannot review yourself"
        );
      }

      /* ================= DUPLICATE REVIEW CHECK ================= */
      boolean alreadyReviewed =
          userReviewRepository.existsByReviewerIdAndRevieweeIdAndTargetIdAndContext(
              reviewerId,
              dto.getRevieweeId(),
              dto.getTargetId(),
              dto.getContext()
          );

      if (alreadyReviewed) {
        logger.warn(
            "{} | Duplicate review attempt | reviewerId={}, revieweeId={}, targetId={}, context={}",
            methodName, reviewerId, dto.getRevieweeId(),
            dto.getTargetId(), dto.getContext()
        );

        return baseResponse.errorResponse(
            HttpStatus.BAD_REQUEST,
            "You have already reviewed this item"
        );
      }

      /* ================= BUILD REVIEW ================= */
      UserReview userReview = new UserReview();
      userReview.setReviewerId(reviewerId);
      userReview.setReviewerName(jwtPayloadDto.getFullName());
      userReview.setReviewerImage(null);
      userReview.setRevieweeId(dto.getRevieweeId());
      userReview.setRating(dto.getRating());
      userReview.setComment(dto.getComment());
      userReview.setContext(dto.getContext());
      userReview.setEdit(false);

      /* ================= CONTEXT HANDLING ================= */
      if (dto.getContext() == ReviewContext.JOB) {

        Document jobDocument = mongoTemplateCommonRepo.findOneByFilterAndProjection(
            new Document(Literal._id, dto.getTargetId()),
            new Document()
                .append(Literal.job_title, Literal.ONE_VALUE)
                .append(Literal.status, Literal.ONE_VALUE)
                .append(Literal.clientId, Literal.ONE_VALUE),
            Literal.JOB_DB_NAME
        );

        if (jobDocument == null || jobDocument.isEmpty()) {
          logger.warn("{} | Job not found | jobId={}",
              methodName, dto.getTargetId());

          return baseResponse.errorResponse(
              HttpStatus.NOT_FOUND,
              "Job not found"
          );
        }

        String jobStatus = jobDocument.getString(Literal.status);

        if (!JobStatus.COMPLETED.name().equals(jobStatus)) {
          logger.info(
              "{} | Review rejected: job not completed | reviewerId={}, jobId={}, status={}",
              methodName,
              reviewerId,
              dto.getTargetId(),
              jobStatus
          );
          return baseResponse.errorResponse(
              HttpStatus.BAD_REQUEST,
              "You can review only after the job is completed"
          );
        }

        Long clientId = jobDocument.getLong(Literal.clientId);

        userReview.setSource(
            reviewerId.equals(clientId)
                ? UserRole.EXPERT
                : UserRole.CLIENT
        );

        userReview.setTargetId(dto.getTargetId());
        userReview.setTargetTitle(jobDocument.getString(Literal.job_title));
        userReview.setTargetImage(null);
      }

      /* ================= SAVE REVIEW ================= */
      userReviewRepository.save(userReview);

      /* ================= UPDATE RATING STATS ================= */
      int updatedRows = userRepository.updateRatingStats(
          dto.getRevieweeId(),
          dto.getRating()
      );

      if (updatedRows == 0) {
        logger.error(
            "{} | Review saved but rating stats not updated | revieweeId={}, rating={}",
            methodName,
            dto.getRevieweeId(),
            dto.getRating()
        );
      } else {
        logger.info(
            "{} | Rating stats updated successfully | revieweeId={}, rating={}",
            methodName,
            dto.getRevieweeId(),
            dto.getRating()
        );
      }

      logger.info(
          "{} | Review added successfully | reviewerId={}, revieweeId={}, targetId={}, context={}",
          methodName, reviewerId, dto.getRevieweeId(),
          dto.getTargetId(), dto.getContext()
      );

      return baseResponse.successResponse("Review submitted successfully");

    } catch (DataIntegrityViolationException ex) {
      // Final protection for race conditions
      logger.warn(
          "{} | Duplicate review blocked by DB | reviewerId={}, revieweeId={}, targetId={}, context={}",
          methodName, reviewerId, dto.getRevieweeId(),
          dto.getTargetId(), dto.getContext()
      );

      return baseResponse.errorResponse(
          HttpStatus.BAD_REQUEST,
          "You have already reviewed this item"
      );
    } catch (Exception ex) {
      logger.error(
          "{} | Failed to add review | payload={}",
          methodName, dto, ex
      );

      return baseResponse.errorResponse(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Unable to submit review at this time"
      );
    }
  }


  /**
   * Fetches paginated reviews for a user profile.
   * Reviews can be fetched for the logged-in user or for a specific user.
   * Context filtering is optional. Pagination is enforced defensively.
   *
   * @param dto request parameters for fetching reviews
   * @param jwtPayloadDto authenticated user details
   * @return paginated list of user reviews
   */
  @Override
  public ResponseEntity<?> getUserProfileReview(
      GetUserReviewRequestDto dto,
      JwtPayloadDto jwtPayloadDto
  ) {

    final String methodName = "getUserProfileReview";

    try {
      long currentTime = DbUtility.getCurrentMilli();
      long loggedInUserId = Long.parseLong(jwtPayloadDto.getUserId());

      /* ================= PAGINATION (DEFENSIVE) ================= */
      int pageNo = Math.max(dto.getPageNo(), Literal.ZERO_VALUE);
      int pageSize =
          Math.min(Math.max(dto.getPageSize(), Literal.ONE_VALUE), Literal.FIFTY_VALUE);

      PageRequest pageRequest = PageRequest.of(pageNo, pageSize);

      /* ================= RESOLVE TARGET USER ================= */
      Long revieweeId =
          dto.getRevieweeId() != null ? dto.getRevieweeId() : loggedInUserId;

      if (dto.getRevieweeId() != null) {
        if (!userRepository.existsById(revieweeId)) {
          logger.warn(
              "{} | Reviewee not found | revieweeId={}",
              methodName, revieweeId
          );

          return baseResponse.errorResponse(
              HttpStatus.BAD_REQUEST,
              "User not found"
          );
        }
      }

      /* ================= FETCH REVIEWS ================= */
      Page<UserReview> userReviewPage;

      if (dto.getContext() == null) {
        userReviewPage =
            userReviewRepository.findReviewsForUser(
                revieweeId,
                dto.getSource(),
                currentTime,
                pageRequest
            );
      } else {
        userReviewPage =
            userReviewRepository.findReviewsForUserByContext(
                revieweeId,
                dto.getContext(),
                dto.getSource(),
                currentTime,
                pageRequest
            );
      }

      /* ================= BUILD RESPONSE ================= */
      Map<String, Object> response = new HashMap<>(Literal.EIGHT_VALUE);
      response.put(Literal.data, userReviewPage.getContent());
      response.put(Literal.currentPage, userReviewPage.getNumber());
      response.put(Literal.pageSize, userReviewPage.getSize());
      response.put(Literal.totalPages, userReviewPage.getTotalPages());
      response.put(Literal.totalElements, userReviewPage.getTotalElements());
      response.put(Literal.hasNext, userReviewPage.hasNext());
      response.put(Literal.hasPrevious, userReviewPage.hasPrevious());

      logger.info(
          "{} | Reviews fetched successfully | revieweeId={}, context={}, page={}, size={}",
          methodName,
          revieweeId,
          dto.getContext(),
          pageNo,
          pageSize
      );

      return baseResponse.successResponse(response);

    } catch (Exception ex) {
      logger.error(
          "{} | Failed to fetch reviews | request={}",
          methodName,
          dto,
          ex
      );

      return baseResponse.errorResponse(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Unable to fetch reviews at this time"
      );
    }
  }

  /**
   * Edits an existing user review.
   * A review can be edited only once. If the review has already been edited
   * or does not exist, the update will be rejected.
   *
   * @param reviewId the ID of the review to edit
   * @param comment  the updated review comment
   * @param rating   the updated rating value
   * @return response entity indicating success or failure
   */
  @Override
  public ResponseEntity<?> editUserProfileReview(
      Long reviewId,
      String comment,
      Integer rating
  ) {

    final String methodName = "editUserProfileReview";

    try {
      /* ================= BASIC VALIDATION ================= */
      if (reviewId == null) {
        return baseResponse.errorResponse(
            HttpStatus.BAD_REQUEST,
            "Review ID is required"
        );
      }

      if (rating == null || rating < Literal.ONE_VALUE || rating > Literal.FIVE_VALUE) {
        return baseResponse.errorResponse(
            HttpStatus.BAD_REQUEST,
            "Rating must be between 1 and 5"
        );
      }

      if (comment != null && comment.length() > 2000) {
        return baseResponse.errorResponse(
            HttpStatus.BAD_REQUEST,
            "Comment must not exceed 2000 characters"
        );
      }

      /* ================= ATOMIC UPDATE ================= */
      int updatedRows =
          userReviewRepository.updateReviewOnce(
              reviewId,
              comment,
              rating
          );

      if (updatedRows == 0) {
        return baseResponse.errorResponse(
            HttpStatus.BAD_REQUEST,
            "This review cannot be edited or does not exist"
        );
      }

      logger.info(
          "{} | Review edited successfully | reviewId={}",
          methodName,
          reviewId
      );

      return baseResponse.successResponse("Review updated successfully");

    } catch (Exception ex) {
      logger.error(
          "{} | Failed to edit review | reviewId={}",
          methodName,
          reviewId,
          ex
      );

      return baseResponse.errorResponse(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Unable to update review at this time"
      );
    }
  }
}
