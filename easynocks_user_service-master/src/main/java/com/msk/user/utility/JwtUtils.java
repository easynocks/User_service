package com.msk.user.utility;

import com.easynoks.database.constant.Literal;
import com.easynoks.database.dto.jwt.JwtPayloadDto;
import java.util.Map;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * This is a jwt Utils class.
 *
 * @author Kousik Manik
 */
@Component
public class JwtUtils {

  /**
   * This is a extract jwt payload method.
   *
   * @return @{@link JwtPayloadDto}
   */
  public JwtPayloadDto extractJwtPayload() {
    JwtAuthenticationToken authentication =
        (JwtAuthenticationToken) SecurityContextHolder.getContext().getAuthentication();

    if (authentication == null) {
      return null;
    }

    Map<String, Object> claims = authentication.getTokenAttributes();

    JwtPayloadDto dto = new JwtPayloadDto();
    dto.setUserId((String) claims.get(Literal.userId));
    dto.setMobileNumber((String) claims.get(Literal.mobileNumber));
    dto.setEmailId((String) claims.get(Literal.email));
    dto.setFullName((String) claims.get(Literal.fullName));
    dto.setUserUuid((String) claims.get(Literal.userUuid));
    dto.setStatus((String) claims.get(Literal.status));
    dto.setRole((String) claims.get(Literal.role));
    dto.setTokenType((String) claims.get(Literal.tokenType));
    dto.setLanguage((String) claims.get(Literal.language));
    dto.setPhoneVerified((Boolean) claims.get(Literal.isPhoneVerified));
    dto.setCreatedAtMs((Long) claims.get(Literal.createdAtMs));
    return dto;
  }
}

