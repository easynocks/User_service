package com.msk.user.service;

import com.easynoks.database.dto.jwt.JwtPayloadDto;
import jakarta.servlet.http.HttpServletRequest;
import reactor.core.publisher.Mono;

/**
 * This is a location Update Service For Geo Location Search.
 *
 * @author Kousik Manik
 */
public interface UserLocationUpdateService {

  public Mono<Boolean> updateUserCurrentLocation(HttpServletRequest httpServletRequest, JwtPayloadDto jwtPayloadDto);

}