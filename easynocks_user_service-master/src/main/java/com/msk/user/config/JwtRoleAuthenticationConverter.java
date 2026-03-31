package com.msk.user.config;

import com.easynoks.database.constant.Literal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Converts JWT role claims into Spring Security authorities.
 */
public class JwtRoleAuthenticationConverter
    implements Converter<Jwt, AbstractAuthenticationToken> {

  /**
   * This Is An Conver Method.
   */
  @Override
  public AbstractAuthenticationToken convert(Jwt jwt) {

    Map<String, Object> claims = jwt.getClaims();

    Collection<SimpleGrantedAuthority> authorities = extractAuthorities(claims);

    return new JwtAuthenticationToken(jwt, authorities);
  }

  /**
   * Collect The Authorities.
   */
  private Collection<SimpleGrantedAuthority> extractAuthorities(
      Map<String, Object> claims) {
    // Case 2: role = "ROLE_USER"
    if (claims.get(Literal.role) instanceof String role) {
      return List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }

    return List.of();
  }
}

