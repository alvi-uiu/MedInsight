/* (C) 2024 */
package com.tess4j.rest.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import java.security.Key;
import java.util.Date;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class JwtUtil {

  private static final Logger LOGGER = LoggerFactory.getLogger(JwtUtil.class);

  // Use a secure key (at least 256 bits for HS256)
  private static final String SECRET =
      "medinsight-secure-secret-key-for-jwt-signing-at-least-32-characters-long";
  private static final Key KEY = Keys.hmacShaKeyFor(SECRET.getBytes());
  private static final long EXPIRATION = 86400000; // 24 hours

  public String generateToken(String username) {
    return Jwts.builder()
        .subject(username)
        .claim("type", "access")
        .issuedAt(new Date())
        .expiration(new Date(System.currentTimeMillis() + EXPIRATION))
        .signWith(KEY)
        .compact();
  }

  public String extractUsername(String token) {
    return extractClaims(token).getSubject();
  }

  public boolean validateToken(String token) {
    try {
      extractClaims(token);
      return !isTokenExpired(token);
    } catch (ExpiredJwtException e) {
      LOGGER.warn("Token expired: {}", e.getMessage());
      return false;
    } catch (UnsupportedJwtException e) {
      LOGGER.warn("Unsupported token: {}", e.getMessage());
      return false;
    } catch (MalformedJwtException e) {
      LOGGER.warn("Malformed token: {}", e.getMessage());
      return false;
    } catch (SignatureException e) {
      LOGGER.warn("Invalid signature: {}", e.getMessage());
      return false;
    } catch (IllegalArgumentException e) {
      LOGGER.warn("Token is null or empty: {}", e.getMessage());
      return false;
    }
  }

  private Claims extractClaims(String token) {
    return Jwts.parser()
        .verifyWith((javax.crypto.SecretKey) KEY)
        .build()
        .parseSignedClaims(token)
        .getPayload();
  }

  private boolean isTokenExpired(String token) {
    return extractClaims(token).getExpiration().before(new Date());
  }
}
