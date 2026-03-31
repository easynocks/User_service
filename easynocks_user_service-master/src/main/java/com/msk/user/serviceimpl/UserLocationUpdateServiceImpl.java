package com.msk.user.serviceimpl;

import com.easynoks.database.cache.ReactiveRedisGeoHelper;
import com.easynoks.database.dto.jwt.JwtPayloadDto;
import com.msk.user.service.UserLocationUpdateService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

/**
 * This is a user location update service implementation class .
 *
 * @author Kousik Manik
 */
@Service
public class UserLocationUpdateServiceImpl implements UserLocationUpdateService {

  @Autowired
  private ReactiveRedisGeoHelper reactiveRedisGeoHelper;

  private static final Logger logger = LoggerFactory.getLogger(UserLocationUpdateServiceImpl.class);

  /**
   * Updates the current user's location in Redis GEO store using the latitude and longitude
   * provided in HTTP request headers ({@code X-Latitude} and {@code X-Longitude}).
   *
   * <p>This method extracts location headers from the request, validates and parses them,
   * and then updates the user's location asynchronously in Redis using the
   * {@link org.springframework.data.redis.core.ReactiveGeoOperations} API.</p>
   *
   * @param httpServletRequest the incoming HTTP request containing latitude and longitude headers
   * @param jwtPayloadDto the JWT payload containing authenticated user details (UUID, etc.)
   * @return a {@link reactor.core.publisher.Mono Mono}&lt;{@link java.lang.Boolean Boolean}&gt;
   *         that emits {@code true} if the update was successful,
   *         or {@code false} in case of failure or invalid input
   */
  @Override
  public Mono<Boolean> updateUserCurrentLocation(HttpServletRequest httpServletRequest, JwtPayloadDto jwtPayloadDto) {
    final String userUuid = jwtPayloadDto.getUserUuid();
    final String latHeader = httpServletRequest.getHeader("X-Latitude");
    final String lonHeader = httpServletRequest.getHeader("X-Longitude");

    logger.debug("Received location update request for userUuid={}, X-Latitude={}, X-Longitude={}",
        userUuid, latHeader, lonHeader);

    // Validate and parse geolocation
    if (latHeader == null || lonHeader == null) {
      logger.warn("Missing geolocation headers for userUuid={}", userUuid);
      return Mono.just(false);
    }

    double latitude;
    double longitude;
    try {
      latitude = Double.parseDouble(latHeader);
      longitude = Double.parseDouble(lonHeader);
    } catch (NumberFormatException nfe) {
      logger.warn("Invalid geolocation format for userUuid={}, lat={}, lon={}",
          userUuid, latHeader, lonHeader);
      return Mono.just(false);
    }

    // Update Redis GEOSET asynchronously
    return reactiveRedisGeoHelper.updateUserLocation(userUuid, latitude, longitude)
        .doOnSubscribe(sub -> logger.info("Updating Redis GEO location for userUuid={}, lat={}, lon={}",
            userUuid, latitude, longitude))
        .doOnNext(count -> logger.info("Redis GEO update successful for userUuid={}, count={}",
            userUuid, count))
        .map(count -> count != null && count > 0)
        .onErrorResume(e -> {
          logger.error("Error updating Redis GEO location for userUuid={}: {}", userUuid, e.getMessage(), e);
          return Mono.just(false);
        });
  }
}
