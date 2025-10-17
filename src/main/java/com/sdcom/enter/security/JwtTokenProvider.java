package com.sdcom.enter.security;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;

@Component
public class JwtTokenProvider {
  
  private static final Logger logger = LoggerFactory.getLogger(JwtTokenProvider.class);
  
  @Value("${jwt.secret}")
  private String jwtSecret;
  
  @Value("${jwt.expiration}")
  private long jwtExpirationMs;
  
  @Value("${jwt.refresh-expiration}")
  private long jwtRefreshExpirationMs;
  
  // Access Token 생성 (기존 메서드)
  public String generateToken(Authentication authentication) {
    return generateAccessToken(authentication);
  }
  
  // Access Token 생성
  public String generateAccessToken(Authentication authentication) {
    UserDetails userPrincipal = (UserDetails) authentication.getPrincipal();
    
    SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes());
    
    return Jwts.builder()
        .subject(userPrincipal.getUsername())
        .issuedAt(new Date())
        .expiration(new Date(System.currentTimeMillis() + jwtExpirationMs))
        .signWith(key)
        .compact();
  }
  
  // Refresh Token 생성
  public String generateRefreshToken(String email) {
    SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes());
    
    return Jwts.builder()
        .subject(email)
        .issuedAt(new Date())
        .expiration(new Date(System.currentTimeMillis() + jwtRefreshExpirationMs))
        .signWith(key)
        .compact();
  }
  
  // JWT에서 사용자 이메일 추출
  public String getUserEmailFromToken(String token) {
    SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes());
    
    return Jwts.parser()
        .verifyWith(key)
        .build()
        .parseSignedClaims(token)
        .getPayload()
        .getSubject();
  }
  
  // JWT 토큰 유효성 검증 (기존 메서드)
  public boolean validateToken(String token) {
    return validateAccessToken(token);
  }
  
  // Access Token 유효성 검증
  public boolean validateAccessToken(String token) {
    try {
      SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes());
      Jwts.parser()
          .verifyWith(key)
          .build()
          .parseSignedClaims(token);
      return true;
    } catch (MalformedJwtException ex) {
      logger.error("잘못된 Access Token");
    } catch (ExpiredJwtException ex) {
      logger.error("만료된 Access Token");
    } catch (UnsupportedJwtException ex) {
      logger.error("지원되지 않는 Access Token");
    } catch (IllegalArgumentException ex) {
      logger.error("Access Token 클레임이 비어있습니다");
    }
    return false;
  }
  
  // Refresh Token 유효성 검증
  public boolean validateRefreshToken(String token) {
    try {
      SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes());
      Jwts.parser()
          .verifyWith(key)
          .build()
          .parseSignedClaims(token);
      return true;
    } catch (MalformedJwtException ex) {
      logger.error("잘못된 Refresh Token");
    } catch (ExpiredJwtException ex) {
      logger.error("만료된 Refresh Token");
    } catch (UnsupportedJwtException ex) {
      logger.error("지원되지 않는 Refresh Token");
    } catch (IllegalArgumentException ex) {
      logger.error("Refresh Token 클레임이 비어있습니다");
    }
    return false;
  }
  
  // Refresh Token 만료 시간 반환
  public java.time.LocalDateTime getRefreshTokenExpiry() {
    // 설정값을 일 단위로 변환 (밀리초 → 일)
    long days = jwtRefreshExpirationMs / (24 * 60 * 60 * 1000L);
    return java.time.LocalDateTime.now().plusDays(days);
  }
  
}

