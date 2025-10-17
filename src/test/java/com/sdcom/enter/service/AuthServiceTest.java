package com.sdcom.enter.service;

import com.sdcom.enter.dto.AuthResponse;
import com.sdcom.enter.dto.SignInRequest;
import com.sdcom.enter.dto.SignUpRequest;
import com.sdcom.enter.entity.User;
import com.sdcom.enter.exception.DuplicateEmailException;
import com.sdcom.enter.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.*;

/**
 * AuthService 단위 테스트
 */
@SpringBootTest
@Transactional
class AuthServiceTest {
  
  @Autowired
  private AuthService authService;
  
  @Autowired
  private UserRepository userRepository;
  
  @BeforeEach
  void setUp() {
    // 각 테스트 전에 DB 초기화
    userRepository.deleteAll();
  }
  
  @Test
  @DisplayName("회원가입 성공")
  void signUp_Success() {
    // Given
    SignUpRequest request = new SignUpRequest(
        "test@example.com",
        "password123",
        "테스트 사용자"
    );
    
    // When
    authService.signUp(request);
    
    // Then
    User savedUser = userRepository.findByEmail("test@example.com")
        .orElseThrow();
    
    assertThat(savedUser).isNotNull();
    assertThat(savedUser.getEmail()).isEqualTo("test@example.com");
    assertThat(savedUser.getName()).isEqualTo("테스트 사용자");
    assertThat(savedUser.getRole()).isEqualTo(User.Role.ROLE_USER);
    // 비밀번호가 암호화되었는지 확인
    assertThat(savedUser.getPassword()).isNotEqualTo("password123");
    assertThat(savedUser.getPassword()).startsWith("$2a$");  // BCrypt 형식
  }
  
  @Test
  @DisplayName("이메일 중복 시 회원가입 실패")
  void signUp_DuplicateEmail_ThrowsException() {
    // Given
    SignUpRequest firstRequest = new SignUpRequest(
        "duplicate@example.com",
        "password123",
        "첫 번째 사용자"
    );
    authService.signUp(firstRequest);
    
    SignUpRequest duplicateRequest = new SignUpRequest(
        "duplicate@example.com",
        "password456",
        "두 번째 사용자"
    );
    
    // When & Then
    assertThatThrownBy(() -> authService.signUp(duplicateRequest))
        .isInstanceOf(DuplicateEmailException.class)
        .hasMessageContaining("이미 사용 중인 이메일");
  }
  
  @Test
  @DisplayName("로그인 성공 및 JWT 토큰 발급")
  void signIn_Success() {
    // Given - 먼저 회원가입
    SignUpRequest signUpRequest = new SignUpRequest(
        "signin@example.com",
        "password123",
        "로그인 테스트"
    );
    authService.signUp(signUpRequest);
    
    // When - 로그인
    SignInRequest signInRequest = new SignInRequest(
        "signin@example.com",
        "password123"
    );
    AuthResponse response = authService.signIn(signInRequest);
    
    // Then
    assertThat(response).isNotNull();
    assertThat(response.getAccessToken()).isNotNull();
    assertThat(response.getAccessToken()).isNotEmpty();
    assertThat(response.getRefreshToken()).isNotNull();
    assertThat(response.getRefreshToken()).isNotEmpty();
    assertThat(response.getType()).isEqualTo("Bearer");
    assertThat(response.getEmail()).isEqualTo("signin@example.com");
    assertThat(response.getName()).isEqualTo("로그인 테스트");
    // JWT 토큰 형식 확인
    assertThat(response.getAccessToken()).contains(".");  // JWT는 점으로 구분
    assertThat(response.getRefreshToken()).contains(".");  // JWT는 점으로 구분
  }
  
  @Test
  @DisplayName("잘못된 비밀번호로 로그인 실패")
  void signIn_WrongPassword_ThrowsException() {
    // Given - 먼저 회원가입
    SignUpRequest signUpRequest = new SignUpRequest(
        "wrongpw@example.com",
        "password123",
        "테스트"
    );
    authService.signUp(signUpRequest);
    
    // When & Then - 잘못된 비밀번호로 로그인
    SignInRequest signInRequest = new SignInRequest(
        "wrongpw@example.com",
        "wrongpassword"
    );
    
    assertThatThrownBy(() -> authService.signIn(signInRequest))
        .isInstanceOf(BadCredentialsException.class);
  }
  
  @Test
  @DisplayName("존재하지 않는 사용자 로그인 실패")
  void signIn_UserNotFound_ThrowsException() {
    // Given
    SignInRequest signInRequest = new SignInRequest(
        "notexist@example.com",
        "password123"
    );
    
    // When & Then
    assertThatThrownBy(() -> authService.signIn(signInRequest))
        .isInstanceOf(BadCredentialsException.class);
  }
  
  @Test
  @DisplayName("비밀번호 암호화 검증")
  void signUp_PasswordEncryption() {
    // Given
    String plainPassword = "mySecretPassword123";
    SignUpRequest request = new SignUpRequest(
        "encrypt@example.com",
        plainPassword,
        "암호화 테스트"
    );
    
    // When
    authService.signUp(request);
    
    // Then
    User savedUser = userRepository.findByEmail("encrypt@example.com")
        .orElseThrow();
    
    // 원본 비밀번호와 다르게 저장되어야 함
    assertThat(savedUser.getPassword()).isNotEqualTo(plainPassword);
    // BCrypt 형식인지 확인
    assertThat(savedUser.getPassword()).startsWith("$2a$");
    assertThat(savedUser.getPassword().length()).isGreaterThan(50);
  }
  
  @Test
  @DisplayName("여러 사용자 회원가입 성공")
  void signUp_MultipleUsers_Success() {
    // Given
    SignUpRequest request1 = new SignUpRequest("user1@example.com", "password123", "사용자1");
    SignUpRequest request2 = new SignUpRequest("user2@example.com", "password123", "사용자2");
    SignUpRequest request3 = new SignUpRequest("user3@example.com", "password123", "사용자3");
    
    // When
    authService.signUp(request1);
    authService.signUp(request2);
    authService.signUp(request3);
    
    // Then
    assertThat(userRepository.count()).isEqualTo(3);
    assertThat(userRepository.existsByEmail("user1@example.com")).isTrue();
    assertThat(userRepository.existsByEmail("user2@example.com")).isTrue();
    assertThat(userRepository.existsByEmail("user3@example.com")).isTrue();
  }
  
}

