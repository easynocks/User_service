package com.msk.user.serviceimpl;

import com.easynoks.database.constant.Literal;
import com.easynoks.database.constant.MongoDbLiteral;
import com.easynoks.database.dto.jwt.JwtPayloadDto;
import com.easynoks.database.dto.request.AddWishListRequestDto;
import com.easynoks.database.dto.response.AdResponseDto;
import com.easynoks.database.dto.response.AddWishListResponseDto;
import com.easynoks.database.dto.response.JobDetailsResponseDto;
import com.easynoks.database.enums.AdStatus;
import com.easynoks.database.enums.CurrencyEnum;
import com.easynoks.database.enums.MeasurementUnit;
import com.easynoks.database.enums.PaymentMode;
import com.easynoks.database.enums.ProductType;
import com.easynoks.database.model.mongo.Ad;
import com.easynoks.database.model.mongo.Job;
import com.easynoks.database.model.profile.WishlistProduct;
import com.easynoks.database.repository.WishlistProductRepository;
import com.easynoks.database.repository.mongoRepo.AdRepository;
import com.easynoks.database.repository.mongoRepo.JobRepository;
import com.easynoks.database.repository.mongoTemplateRepo.MongoTemplateCommonRepo;
import com.easynoks.database.utility.DbUtility;
import com.easynoks.database.utility.ImageUploadUtility;
import com.msk.user.response.BaseResponse;
import com.msk.user.service.WishListService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

/**
 * This Is a Wish List Service Implementation Class.
 *
 * @author Kousik Manik
 */
@Service
public class WishListServiceImpl implements WishListService {

  @Autowired
  private WishlistProductRepository wishlistProductRepository;

  @Autowired
  private JobRepository jobRepository;

  @Autowired
  private AdRepository adRepository;

  @Autowired
  private ImageUploadUtility imageUploadUtility;

  @Autowired
  private MongoTemplateCommonRepo mongoTemplateCommonRepo;

  @Autowired
  private BaseResponse baseResponse;

  private static final Logger logger = LoggerFactory.getLogger(WishListServiceImpl.class);

  /**
   * Adds a product to the user's wishlist.
   *
   * <p>This method validates the product existence based on product type
   * (JOB or MARKETPLACE) and then persists the wishlist entry for the user.</p>
   *
   * @param dto           request DTO containing productId and productType
   * @param jwtPayloadDto JWT payload containing authenticated user details
   * @return ResponseEntity with success or error response
   */
  @Override
  public ResponseEntity<?> addToWishList(
      AddWishListRequestDto dto,
      JwtPayloadDto jwtPayloadDto
  ) {
    Long userId = null;

    try {
      userId = Long.valueOf(jwtPayloadDto.getUserId());
      logger.info("Add to wishlist request received | userId={} | productType={} | productId={}",
          userId, dto.getProductType(), dto.getProductId());

      // Validate product existence
      if (ProductType.JOB.equals(dto.getProductType())) {

        if (!jobRepository.existsById(dto.getProductId())) {
          logger.warn("Job not found | productId={} | userId={}", dto.getProductId(), userId);
          return baseResponse.errorResponse(
              HttpStatus.BAD_REQUEST,
              "Job does not exist"
          );
        }

      } else if (ProductType.MARKETPLACE.equals(dto.getProductType())) {

        if (!adRepository.existsById(dto.getProductId())) {
          logger.warn("Marketplace item not found | productId={} | userId={}",
              dto.getProductId(), userId);
          return baseResponse.errorResponse(
              HttpStatus.BAD_REQUEST,
              "Marketplace product does not exist"
          );
        }

      } else {
        logger.warn("Invalid product type | productType={} | userId={}",
            dto.getProductType(), userId);
        return baseResponse.errorResponse(
            HttpStatus.BAD_REQUEST,
            "Invalid product type"
        );
      }

      if (wishlistProductRepository
          .existsByUserIdAndProductTypeAndProductIdAndActive(
              userId,
              dto.getProductType().name(),
              dto.getProductId(),
              Literal.TRUE
          )) {

        logger.warn(
            "Wishlist entry not found | userId={} | productType={} | productId={}",
            userId,
            dto.getProductType(),
            dto.getProductId()
        );

        return baseResponse.errorResponse(
            HttpStatus.BAD_REQUEST,
            "Wishlist item does not exist or is inactive"
        );
      }


      WishlistProduct wishlistProduct = new WishlistProduct();
      wishlistProduct.setUserId(userId);
      wishlistProduct.setProductId(dto.getProductId());
      wishlistProduct.setProductType(dto.getProductType().name());
      wishlistProduct.setActive(Literal.TRUE);

      wishlistProductRepository.save(wishlistProduct);

      logger.info("Product added to wishlist successfully | userId={} | productType={} | productId={}",
          userId, dto.getProductType(), dto.getProductId());

      return baseResponse.successResponse("Product added to wishlist");

    } catch (Exception e) {
      logger.error("Error while adding product to wishlist | userId={} | productType={} | productId={}",
          userId, dto.getProductType(), dto.getProductId(), e);

      return baseResponse.errorResponse(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Failed to add product to wishlist"
      );
    }
  }

  /**
   * Fetches the wishlist of the authenticated user with pagination support.
   *
   * <p>This method retrieves active wishlist items for the user, groups them
   * by product type (JOB / MARKETPLACE), fetches corresponding product details
   * from MongoDB, and builds a paginated response.</p>
   *
   * @param jwtPayloadDto JWT payload containing authenticated user details
   * @param pageNo        page number (0-based)
   * @param pageSize      number of records per page
   * @return ResponseEntity containing paginated wishlist response
   */
  @Override
  public ResponseEntity<?> getWishList(
      JwtPayloadDto jwtPayloadDto,
      Integer pageNo,
      Integer pageSize
  ) {
    Long userId = null;

    try {
      userId = Long.valueOf(jwtPayloadDto.getUserId());

      /* ================= PAGINATION (DEFENSIVE) ================= */
      int safePageNo = Math.max(pageNo, Literal.ZERO_VALUE);

      // Validation
      if (pageNo < Literal.ZERO_VALUE) {
        logger.warn("Invalid pageNo received | pageNo={}", pageNo);
        return baseResponse.errorResponse(
            HttpStatus.BAD_REQUEST,
            "pageNo must be 0 or greater"
        );
      }

      int safePageSize =
          Math.min(Math.max(pageSize, Literal.ONE_VALUE), Literal.FIFTY_VALUE);

      PageRequest pageRequest = PageRequest.of(safePageNo, safePageSize);

      logger.info(
          "Fetching wishlist | userId={} | pageNo={} | pageSize={}",
          userId, safePageNo, safePageSize
      );

      Page<WishlistProduct> wishlistPage =
          wishlistProductRepository
              .findByUserIdAndActiveAndCreatedAtMsLessThanEqualOrderByCreatedAtMsDesc(
                  userId,
                  Literal.TRUE,
                  DbUtility.getCurrentMilli(),
                  pageRequest
              );

      if (wishlistPage.isEmpty()) {
        logger.info("Wishlist is empty | userId={}", userId);
      }

      /* ================= COLLECT PRODUCT IDS ================= */
      List<String> jobIds = new ArrayList<>();
      List<String> adIds = new ArrayList<>();

      Long finalUserId = userId;
      wishlistPage.forEach(wishlist -> {
        if (ProductType.JOB.name().equals(wishlist.getProductType())) {
          jobIds.add(wishlist.getProductId());
        } else if (ProductType.MARKETPLACE.name().equals(wishlist.getProductType())) {
          adIds.add(wishlist.getProductId());
        } else {
          logger.warn(
              "Unknown product type in wishlist | userId={} | productId={} | productType={}",
              finalUserId,
              wishlist.getProductId(),
              wishlist.getProductType()
          );
        }
      });

      /* ================= FETCH PRODUCT DETAILS ================= */
      Map<String, Object> jobDetailsMap = new HashMap<>();
      Map<String, Object> adDetailsMap = new HashMap<>();

      if (!jobIds.isEmpty()) {
        getJobsDocument(jobIds).forEach(doc ->
            jobDetailsMap.put(doc.getObjectId(Literal._id).toHexString(), mapToResponseForJobs(doc))
        );
      }

      if (!adIds.isEmpty()) {
        getAdsDocument(adIds).forEach(doc ->
            adDetailsMap.put(doc.getObjectId(Literal._id).toHexString(), mapToResponseForMarketPlace(doc))
        );
      }

      /* ================= BUILD RESPONSE LIST ================= */
      List<AddWishListResponseDto> responseList =
          new ArrayList<>(wishlistPage.getNumberOfElements());

      wishlistPage.forEach(wishlist -> {
        AddWishListResponseDto dto = new AddWishListResponseDto();
        dto.setWishlistId(wishlist.getId());
        dto.setUserId(finalUserId);
        dto.setProductType(wishlist.getProductType());
        dto.setCreatedAt(wishlist.getCreatedAt());
        dto.setCreatedAtStr(wishlist.getCreatedAtStr());

        if (ProductType.JOB.name().equals(wishlist.getProductType())) {
          dto.setProductDetails(jobDetailsMap.get(wishlist.getProductId()));
        } else if (ProductType.MARKETPLACE.name().equals(wishlist.getProductType())) {
          dto.setProductDetails(adDetailsMap.get(wishlist.getProductId()));
        }
        responseList.add(dto);
      });

      /* ================= BUILD PAGINATED RESPONSE ================= */
      Map<String, Object> response = new HashMap<>(Literal.EIGHT_VALUE);
      response.put(Literal.data, responseList);
      response.put(Literal.currentPage, wishlistPage.getNumber());
      response.put(Literal.pageSize, wishlistPage.getSize());
      response.put(Literal.totalPages, wishlistPage.getTotalPages());
      response.put(Literal.totalElements, wishlistPage.getTotalElements());
      response.put(Literal.hasNext, wishlistPage.hasNext());
      response.put(Literal.hasPrevious, wishlistPage.hasPrevious());

      logger.info(
          "Wishlist fetched successfully | userId={} | totalElements={}",
          userId,
          wishlistPage.getTotalElements()
      );

      return baseResponse.successResponse("Wishlist fetched successfully", response);

    } catch (Exception e) {
      logger.error("Error while fetching wishlist | userId={}", userId, e);
      return baseResponse.errorResponse(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Failed to fetch wishlist"
      );
    }
  }

  /**
   * Removes (deactivates) a wishlist product created by the authenticated user.
   * This method performs a soft delete by updating the active flag to false.
   * The operation is allowed only if the wishlist item belongs to
   * the requesting user.
   *
   * @param jwtPayloadDto JWT payload containing authenticated user details
   * @param wishListId    Unique identifier of the wishlist product
   * @return ResponseEntity with success or error response
   */
  @Override
  public ResponseEntity<?> removeWishList(JwtPayloadDto jwtPayloadDto, Long wishListId) {
    Long userId = null;

    try {
      userId = Long.valueOf(jwtPayloadDto.getUserId());

      int updatedRows = wishlistProductRepository
          .updateActiveStatus(wishListId, userId, Literal.FALSE, DbUtility.getCurrentMilli());

      if (updatedRows == Literal.ZERO_VALUE) {
        logger.warn(
            "Wishlist removal failed. wishlistId={}, userId={}",
            wishListId, userId
        );

        return baseResponse.errorResponse(
            HttpStatus.BAD_REQUEST,
            "We couldn’t remove this item. It may not exist or you may not have permission."
        );
      }

      logger.info(
          "Wishlist removed successfully. wishlistId={}, userId={}",
          wishListId, userId
      );

      return baseResponse.successResponse(
          "Item removed from your wishlist successfully."
      );

    } catch (Exception e) {
      logger.error(
          "Error while removing wishlist. wishlistId={}, userId={}",
          wishListId, userId, e
      );

      return baseResponse.errorResponse(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Something went wrong while removing the item. Please try again later."
      );
    }
  }

  /**
   * Fetches job documents from MongoDB for the given list of job IDs.
   *
   * <p>This method queries the Job collection using the provided job IDs
   * and returns a list of matching MongoDB {@link Document} objects.</p>
   *
   * @param jobIds list of job IDs to fetch documents for
   * @return list of job {@link Document}s; empty list if none found or input is empty
   */
  private List<Document> getJobsDocument(List<String> jobIds) {
    try {

      logger.info("Fetching job documents | jobIdsCount={}", jobIds.size());

      Document filter = new Document(Literal._id, new Document(Literal.$in, jobIds));
      Document projection = new Document();

      List<Document> jobDocuments =
          mongoTemplateCommonRepo.findAllByFilterAndProjection(
              filter,
              projection,
              Literal.JOB_DB_NAME
          );

      logger.info("Fetched {} job documents from MongoDB", jobDocuments.size());

      return jobDocuments;

    } catch (Exception e) {
      logger.error("Error while fetching job documents | jobIds={}", jobIds, e);
      return Collections.emptyList();
    }
  }

  /**
   * Fetches advertisement documents from MongoDB for the given list of ad IDs.
   *
   * <p>This method queries the Advertisement collection using the provided
   * ad IDs and returns a list of matching MongoDB {@link Document} objects.</p>
   *
   * @param adIds list of advertisement IDs to fetch documents for
   * @return list of ad {@link Document}s; empty list if none found or input is empty
   */
  private List<Document> getAdsDocument(List<String> adIds) {
    try {

      logger.info("Fetching ad documents | adIdsCount={}", adIds.size());

      Document filter = new Document(
          Literal._id,
          new Document(Literal.$in, adIds)
      );
      Document projection = new Document();

      List<Document> adDocuments =
          mongoTemplateCommonRepo.findAllByFilterAndProjection(
              filter,
              projection,
              MongoDbLiteral.AD_DB_NAME
          );

      logger.info("Fetched {} ad documents from MongoDB", adDocuments.size());

      return adDocuments;

    } catch (Exception e) {
      logger.error("Error while fetching ad documents | adIds={}", adIds, e);
      return Collections.emptyList();
    }
  }

  /**
   * Converts Mongo Document to response dto.
   */
  @SuppressWarnings("unchecked")
  private JobDetailsResponseDto mapToResponseForJobs(Document doc) {
    JobDetailsResponseDto dto = new JobDetailsResponseDto();

    dto.setId(doc.getObjectId(Literal._id).toHexString());
    dto.setClientId(doc.getLong(Literal.clientId));
    dto.setTitle(doc.getString(Literal.job_title));
    dto.setDescription(doc.getString(Literal.job_description));
    dto.setLocationText(doc.getString(Literal.location_text));
    dto.setKm(doc.getDouble(Literal.distanceKm));
    dto.setBudgetMin(getBigDecimal(doc, Literal.budget_min));
    dto.setBudgetMax(getBigDecimal(doc, Literal.budget_max));
    dto.setLat(getBigDecimal(doc, Literal.lat));
    dto.setLng(getBigDecimal(doc, Literal.lng));
    dto.setStatus(doc.getString(Literal.status));
    dto.setSpecificEquipment(doc.getString(Literal.specific_equipment));
    Optional.ofNullable(doc.getString(MongoDbLiteral.currency))
        .flatMap(value -> {
          try {
            return Optional.of(CurrencyEnum.valueOf(value));
          } catch (IllegalArgumentException ex) {
            return Optional.empty();
          }
        })
        .ifPresent(dto::setCurrency);

    Optional.ofNullable(doc.getString(MongoDbLiteral.payment_mode))
        .flatMap(value -> {
          try {
            return Optional.of(PaymentMode.valueOf(value));
          } catch (IllegalArgumentException ex) {
            return Optional.empty();
          }
        })
        .ifPresent(dto::setPaymentMode);
    Optional.ofNullable(doc.getDate(MongoDbLiteral.start_date))
        .ifPresent(dto::setStartDate);
    dto.setCreatedAt(doc.getDate(Literal.created_at));
    dto.setCreatedDate(doc.getString(Literal.created_date));
    dto.setCreatedAtStr(doc.getString(Literal.created_at_str));
    dto.setRequiredSkillIds((List<Long>) doc.get(Literal.skill_ids));
    dto.setAttachments(getAttachmentSafeForJobs(doc));
    return dto;
  }


  /**
   * Convert To Ad Response Dto.
   */
  private AdResponseDto mapToResponseForMarketPlace(Document doc) {

    // ---------- _id ----------
    Object idValue = doc.get(Literal._id);
    String id =
        idValue instanceof org.bson.types.ObjectId
            ? ((org.bson.types.ObjectId) idValue).toHexString()
            : idValue != null ? idValue.toString() : null;

    // ---------- location ----------
    Double lat = null;
    Double lng = null;

    Document location = doc.get(MongoDbLiteral.location, Document.class);
    if (location != null) {
      @SuppressWarnings("unchecked")
      List<Double> coordinates = (List<Double>) location.get(Literal.coordinates);
      if (coordinates != null && coordinates.size() == Literal.TWO_VALUE) {
        lng = coordinates.get(Literal.ZERO_VALUE); // longitude
        lat = coordinates.get(Literal.ONE_VALUE); // latitude
      }
    }

    return new AdResponseDto(
        id,
        doc.getLong(Literal.clientId),
        doc.getString(MongoDbLiteral.title),
        doc.getString(MongoDbLiteral.description),
        doc.getString(MongoDbLiteral.img),
        doc.getString(MongoDbLiteral.category_id),
        Boolean.TRUE.equals(doc.getBoolean(MongoDbLiteral.organic)),
        doc.getDouble(Literal.distanceKm),
        getBigDecimal(doc, MongoDbLiteral.price),
        getBigDecimal(doc, MongoDbLiteral.availableQuantity),
        getBigDecimal(doc, MongoDbLiteral.minOrderQuantity),
        MeasurementUnit.valueOf(doc.getString(MongoDbLiteral.measurement_unit)),
        doc.getInteger(MongoDbLiteral.freshness_days),
        lat,
        lng,
        doc.getString(MongoDbLiteral.address),
        AdStatus.valueOf(doc.getString(Literal.status)),
        doc.getLong(Literal.created_at_ms),
        doc.getLong(MongoDbLiteral.updated_at_ms),
        doc.getString(Literal.created_date),
        doc.getString(Literal.created_at_str),
        getAttachmentSafe(doc)
    );

  }

  /**
   * get Big decimal method for extract big decimal.
   */
  private BigDecimal getBigDecimal(Document doc, String field) {
    Object value = doc.get(field);
    return switch (value) {
      case null -> null;
      case BigDecimal bigDecimal -> bigDecimal;
      case String s -> new BigDecimal(s);
      case Number number -> BigDecimal.valueOf(number.doubleValue());
      default -> throw new IllegalArgumentException(
          "Unsupported type for " + field + ": " + value.getClass()
      );
    };

  }


  /**
   * Retrieves Ad attachments from the given document safely.
   * Each attachment is loaded from storage and converted to a Base64 string.
   * Attachments that cannot be loaded are ignored.
   */
  private List<Ad.AdAttachment> getAttachmentSafe(Document document) {

    List<Document> attachmentDocs =
        document.getList(Literal.attachments, Document.class);

    if (attachmentDocs == null || attachmentDocs.isEmpty()) {
      return List.of();
    }

    List<Ad.AdAttachment> result = new ArrayList<Ad.AdAttachment>(attachmentDocs.size());

    for (Document attDoc : attachmentDocs) {
      try {
        Ad.AdAttachment attachment = new Ad.AdAttachment(
            attDoc.get("uuid", String.class),
            attDoc.get("fileUrl", String.class),
            attDoc.get("type", String.class),
            attDoc.get("fileMimeType", String.class),
            attDoc.get("uploadedAt", Date.class).toInstant()
        );

        byte[] fileBytes = imageUploadUtility.get(attachment.getFileUrl());
        attachment.setFileUrl(Base64.getEncoder().encodeToString(fileBytes));

        result.add(attachment);

      } catch (Exception e) {
        logger.warn("Skipping invalid job attachment document: {}", attDoc, e);
      }
    }

    return result;
  }

  /**
   * Retrieves job attachments from the given document safely.
   * Each attachment is loaded from storage and converted to a Base64 string.
   * Attachments that cannot be loaded are ignored.
   */
  private List<Job.JobAttachment> getAttachmentSafeForJobs(Document document) {

    List<Document> attachmentDocs =
        document.getList(Literal.attachments, Document.class);

    if (attachmentDocs == null || attachmentDocs.isEmpty()) {
      return List.of();
    }

    List<Job.JobAttachment> result = new ArrayList<Job.JobAttachment>(attachmentDocs.size());

    for (Document attDoc : attachmentDocs) {
      try {
        Job.JobAttachment attachment = new Job.JobAttachment(
            attDoc.get("uuid", String.class),
            attDoc.get("fileUrl", String.class),
            attDoc.get("type", String.class),
            attDoc.get("fileMimeType", String.class),
            attDoc.get("uploadedAt", Date.class).toInstant()
        );

        byte[] fileBytes = imageUploadUtility.get(attachment.getFileUrl());
        attachment.setFileUrl(Base64.getEncoder().encodeToString(fileBytes));

        result.add(attachment);

      } catch (Exception e) {
        logger.warn("Skipping invalid job attachment document: {}", attDoc, e);
      }
    }

    return result;
  }


}
