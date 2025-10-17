package com.sdcom.enter.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sdcom.enter.dto.SignInRequest;
import com.sdcom.enter.dto.SignUpRequest;
import com.sdcom.enter.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * AuthController 통합 테스트
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthControllerTest {
  
  @Autowired
  private MockMvc mockMvc;
  
  @Autowired
  private ObjectMapper objectMapper;
  
  @Autowired
  private UserRepository userRepository;
  
  @BeforeEach
  void setUp() {
    // 각 테스트 전에 DB 초기화
    userRepository.deleteAll();
  }
  
  @Test
  @DisplayName("회원가입 성공 테스트")
  void signUp_Success() throws Exception {
    // Given
    SignUpRequest request = new SignUpRequest(
        "test@example.com",
        "password123",
        "테스트 사용자"
    );
    
    // When & Then
    mockMvc.perform(post("/api/auth/signup")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andDo(print())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("회원가입이 완료되었습니다"))
        .andExpect(jsonPath("$.data").doesNotExist());
  }
  
  @Test
  @DisplayName("이메일 중복 시 회원가입 실패 - 409 Conflict")
  void signUp_DuplicateEmail_Fail() throws Exception {
    // Given - 첫 번째 사용자 등록
    SignUpRequest firstRequest = new SignUpRequest(
        "duplicate@example.com",
        "password123",
        "첫 번째 사용자"
    );
    
    mockMvc.perform(post("/api/auth/signup")
        .contentType(MediaType.APPLICATION_JSON)
        .content(objectMapper.writeValueAsString(firstRequest)));
    
    // When & Then - 같은 이메일로 재등록 시도
    SignUpRequest duplicateRequest = new SignUpRequest(
        "duplicate@example.com",
        "password456",
        "두 번째 사용자"
    );
    
    mockMvc.perform(post("/api/auth/signup")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(duplicateRequest)))
        .andDo(print())
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.success").value(false))
        .andExpect(jsonPath("$.status").value(409))
        .andExpect(jsonPath("$.error").value("Conflict"))
        .andExpect(jsonPath("$.message").value(containsString("이미 사용 중인 이메일")));
  }
  
  @Test
  @DisplayName("이메일 형식 오류 - 400 Bad Request")
  void signUp_InvalidEmail_Fail() throws Exception {
    // Given
    SignUpRequest request = new SignUpRequest(
        "invalid-email",  // 잘못된 이메일 형식
        "password123",
        "테스트 사용자"
    );
    
    // When & Then
    mockMvc.perform(post("/api/auth/signup")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andDo(print())
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.error").value("Bad Request"))
        .andExpect(jsonPath("$.errors.email").exists());
  }
  
  @Test
  @DisplayName("비밀번호 길이 부족 - 400 Bad Request")
  void signUp_ShortPassword_Fail() throws Exception {
    // Given
    SignUpRequest request = new SignUpRequest(
        "test@example.com",
        "short",  // 8자 미만
        "테스트 사용자"
    );
    
    // When & Then
    mockMvc.perform(post("/api/auth/signup")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andDo(print())
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.errors.password").value(containsString("최소 8자")));
  }
  
  @Test
  @DisplayName("필수 필드 누락 - 400 Bad Request")
  void signUp_MissingFields_Fail() throws Exception {
    // Given
    SignUpRequest request = new SignUpRequest(
        "",  // 이메일 없음
        "",  // 비밀번호 없음
        ""   // 이름 없음
    );
    
    // When & Then
    mockMvc.perform(post("/api/auth/signup")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andDo(print())
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.errors").exists())
        .andExpect(jsonPath("$.errors.email").exists())
        .andExpect(jsonPath("$.errors.password").exists())
        .andExpect(jsonPath("$.errors.name").exists());
  }
  
  @Test
  @DisplayName("로그인 성공 테스트")
  void signIn_Success() throws Exception {
    // Given - 먼저 회원가입
    SignUpRequest signUpRequest = new SignUpRequest(
        "signin@example.com",
        "password123",
        "로그인 테스트"
    );
    
    mockMvc.perform(post("/api/auth/signup")
        .contentType(MediaType.APPLICATION_JSON)
        .content(objectMapper.writeValueAsString(signUpRequest)));
    
    // When & Then - 로그인
    SignInRequest signInRequest = new SignInRequest(
        "signin@example.com",
        "password123"
    );
    
    mockMvc.perform(post("/api/auth/signin")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(signInRequest)))
        .andDo(print())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("로그인에 성공했습니다"))
        .andExpect(jsonPath("$.data.accessToken").exists())
        .andExpect(jsonPath("$.data.accessToken").isString())
        .andExpect(jsonPath("$.data.refreshToken").exists())
        .andExpect(jsonPath("$.data.refreshToken").isString())
        .andExpect(jsonPath("$.data.type").value("Bearer"))
        .andExpect(jsonPath("$.data.email").value("signin@example.com"))
        .andExpect(jsonPath("$.data.name").value("로그인 테스트"));
  }
  
  @Test
  @DisplayName("잘못된 비밀번호로 로그인 실패 - 401 Unauthorized")
  void signIn_WrongPassword_Fail() throws Exception {
    // Given - 먼저 회원가입
    SignUpRequest signUpRequest = new SignUpRequest(
        "wrongpw@example.com",
        "password123",
        "테스트"
    );
    
    mockMvc.perform(post("/api/auth/signup")
        .contentType(MediaType.APPLICATION_JSON)
        .content(objectMapper.writeValueAsString(signUpRequest)));
    
    // When & Then - 잘못된 비밀번호로 로그인
    SignInRequest signInRequest = new SignInRequest(
        "wrongpw@example.com",
        "wrongpassword"
    );
    
    mockMvc.perform(post("/api/auth/signin")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(signInRequest)))
        .andDo(print())
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.success").value(false))
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.error").value("Unauthorized"))
        .andExpect(jsonPath("$.message").value(containsString("이메일 또는 비밀번호")));
  }
  
  @Test
  @DisplayName("존재하지 않는 사용자 로그인 실패 - 401 Unauthorized")
  void signIn_UserNotFound_Fail() throws Exception {
    // Given
    SignInRequest signInRequest = new SignInRequest(
        "notexist@example.com",
        "password123"
    );
    
    // When & Then
    mockMvc.perform(post("/api/auth/signin")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(signInRequest)))
        .andDo(print())
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.success").value(false))
        .andExpect(jsonPath("$.status").value(401));
  }
  
}

