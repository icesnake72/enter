package com.sdcom.enter.security;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collections;

import static org.assertj.core.api.Assertions.*;

/**
 * JwtTokenProvider 단위 테스트
 */
@SpringBootTest
class JwtTokenProviderTest {
  
  @Autowired
  private JwtTokenProvider jwtTokenProvider;
  
  @Test
  @DisplayName("JWT 토큰 생성 성공")
  void generateToken_Success() {
    // Given
    UserDetails userDetails = User.builder()
        .username("test@example.com")
        .password("password")
        .authorities(Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER")))
        .build();
    
    Authentication authentication = new UsernamePasswordAuthenticationToken(
        userDetails, null, userDetails.getAuthorities()
    );
    
    // When
    String token = jwtTokenProvider.generateToken(authentication);
    
    // Then
    assertThat(token).isNotNull();
    assertThat(token).isNotEmpty();
    // JWT는 3개의 파트로 구성 (header.payload.signature)
    assertThat(token.split("\\.")).hasSize(3);
  }
  
  @Test
  @DisplayName("JWT 토큰에서 이메일 추출 성공")
  void getUserEmailFromToken_Success() {
    // Given
    UserDetails userDetails = User.builder()
        .username("extract@example.com")
        .password("password")
        .authorities(Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER")))
        .build();
    
    Authentication authentication = new UsernamePasswordAuthenticationToken(
        userDetails, null, userDetails.getAuthorities()
    );
    
    String token = jwtTokenProvider.generateToken(authentication);
    
    // When
    String email = jwtTokenProvider.getUserEmailFromToken(token);
    
    // Then
    assertThat(email).isEqualTo("extract@example.com");
  }
  
  @Test
  @DisplayName("유효한 JWT 토큰 검증 성공")
  void validateToken_ValidToken_ReturnsTrue() {
    // Given
    UserDetails userDetails = User.builder()
        .username("valid@example.com")
        .password("password")
        .authorities(Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER")))
        .build();
    
    Authentication authentication = new UsernamePasswordAuthenticationToken(
        userDetails, null, userDetails.getAuthorities()
    );
    
    String token = jwtTokenProvider.generateToken(authentication);
    
    // When
    boolean isValid = jwtTokenProvider.validateToken(token);
    
    // Then
    assertThat(isValid).isTrue();
  }
  
  @Test
  @DisplayName("잘못된 형식의 JWT 토큰 검증 실패")
  void validateToken_MalformedToken_ReturnsFalse() {
    // Given
    String malformedToken = "invalid.jwt.token";
    
    // When
    boolean isValid = jwtTokenProvider.validateToken(malformedToken);
    
    // Then
    assertThat(isValid).isFalse();
  }
  
  @Test
  @DisplayName("빈 토큰 검증 실패")
  void validateToken_EmptyToken_ReturnsFalse() {
    // Given
    String emptyToken = "";
    
    // When
    boolean isValid = jwtTokenProvider.validateToken(emptyToken);
    
    // Then
    assertThat(isValid).isFalse();
  }
  
  @Test
  @DisplayName("null 토큰 검증 실패")
  void validateToken_NullToken_ReturnsFalse() {
    // Given
    String nullToken = null;
    
    // When
    boolean isValid = jwtTokenProvider.validateToken(nullToken);
    
    // Then
    assertThat(isValid).isFalse();
  }
  
  @Test
  @DisplayName("JWT 토큰 일관성 테스트 - 같은 사용자는 다른 토큰 생성")
  void generateToken_SameUser_DifferentTokens() {
    // Given
    UserDetails userDetails = User.builder()
        .username("same@example.com")
        .password("password")
        .authorities(Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER")))
        .build();
    
    Authentication authentication = new UsernamePasswordAuthenticationToken(
        userDetails, null, userDetails.getAuthorities()
    );
    
    // When - 두 번 토큰 생성
    String token1 = jwtTokenProvider.generateToken(authentication);
    
    // 약간의 시간 차이를 위해 sleep
    try {
      Thread.sleep(1000);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
    
    String token2 = jwtTokenProvider.generateToken(authentication);
    
    // Then - 발급 시간(iat)이 다르므로 토큰도 달라야 함
    assertThat(token1).isNotEqualTo(token2);
    
    // 하지만 둘 다 유효해야 함
    assertThat(jwtTokenProvider.validateToken(token1)).isTrue();
    assertThat(jwtTokenProvider.validateToken(token2)).isTrue();
    
    // 둘 다 같은 이메일을 추출해야 함
    assertThat(jwtTokenProvider.getUserEmailFromToken(token1)).isEqualTo("same@example.com");
    assertThat(jwtTokenProvider.getUserEmailFromToken(token2)).isEqualTo("same@example.com");
  }
  
}

