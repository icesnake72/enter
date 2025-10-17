package com.sdcom.enter.controller;

import com.sdcom.enter.dto.ApiResponse;
import com.sdcom.enter.dto.AuthResponse;
import com.sdcom.enter.dto.RefreshTokenRequest;
import com.sdcom.enter.dto.SignInRequest;
import com.sdcom.enter.dto.SignUpRequest;
import com.sdcom.enter.dto.TokenResponse;
import com.sdcom.enter.entity.User;
import com.sdcom.enter.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 인증 관련 API 컨트롤러
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {
  
  @Autowired
  private AuthService authService;
  
  /**
   * 회원가입
   * @Valid는 Spring MVC와 Bean Validation(JSR-380/303 표준)의 핵심 연결고리입니다.
   * 즉, 컨트롤러에서 들어오는 요청 데이터(요청 본문, 쿼리, 폼 등)가 유효한지 자동 검증해주는 어노테이션이에요.
   * 
   * @param request 회원가입 요청 정보 (이메일, 비밀번호, 이름)
   * @return 표준 API 응답
   */
  @PostMapping("/signup")
  public ResponseEntity<ApiResponse<Void>> signUp(@Valid @RequestBody SignUpRequest request) {
    authService.signUp(request);
    return ResponseEntity.ok(ApiResponse.success("회원가입이 완료되었습니다"));
  }
  
  /**
   * 로그인
   * 
   * @param request 로그인 요청 정보 (이메일, 비밀번호)
   * @param httpRequest HTTP 요청 객체 (IP 주소 추출용)
   * @return 표준 API 응답 (JWT 토큰 및 사용자 정보 포함)
   */
  @PostMapping("/signin")
  public ResponseEntity<ApiResponse<AuthResponse>> signIn(
      @Valid @RequestBody SignInRequest request,
      HttpServletRequest httpRequest) {
    
    // 클라이언트 IP 주소 추출
    String clientIp = getClientIpAddress(httpRequest);
    
    AuthResponse authResponse = authService.signIn(request, clientIp);
    return ResponseEntity.ok(
        ApiResponse.success("로그인에 성공했습니다", authResponse)
    );
  }
  
  /**
   * 클라이언트 IP 주소 추출
   * 
   * @param request HTTP 요청 객체
   * @return 클라이언트 IP 주소
   */
  private String getClientIpAddress(HttpServletRequest request) {
    String xForwardedFor = request.getHeader("X-Forwarded-For");
    if (xForwardedFor != null && !xForwardedFor.isEmpty() && !"unknown".equalsIgnoreCase(xForwardedFor)) {
      return xForwardedFor.split(",")[0].trim();
    }
    
    String xRealIp = request.getHeader("X-Real-IP");
    if (xRealIp != null && !xRealIp.isEmpty() && !"unknown".equalsIgnoreCase(xRealIp)) {
      return xRealIp;
    }
    
    String xForwardedProto = request.getHeader("X-Forwarded-Proto");
    if (xForwardedProto != null && !xForwardedProto.isEmpty() && !"unknown".equalsIgnoreCase(xForwardedProto)) {
      return request.getRemoteAddr();
    }
    
    return request.getRemoteAddr();
  }
  
  /**
   * Refresh Token을 사용하여 새로운 Access Token 발급
   * 
   * @param request Refresh Token 요청 정보
   * @return 표준 API 응답 (새로운 Access Token과 Refresh Token 포함)
   */
  @PostMapping("/refresh")
  public ResponseEntity<ApiResponse<TokenResponse>> refreshToken(@Valid @RequestBody RefreshTokenRequest request) {
    TokenResponse tokenResponse = authService.refreshToken(request);
    return ResponseEntity.ok(
        ApiResponse.success("토큰이 갱신되었습니다", tokenResponse)
    );
  }
  
  /**
   * 로그아웃
   * Refresh Token을 무효화하여 완전한 로그아웃을 처리합니다.
   * 
   * @return 표준 API 응답
   */
  @PostMapping("/signout")
  public ResponseEntity<ApiResponse<Void>> signOut() {
    // 현재 로그인한 사용자 정보 가져오기
    org.springframework.security.core.Authentication authentication = 
        org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
    
    if (authentication != null && authentication.isAuthenticated()) {
      String userEmail = authentication.getName();
      authService.logout(userEmail);
    }
    
    return ResponseEntity.ok(ApiResponse.success("로그아웃되었습니다"));
  }
  
  /**
   * 테스트용 보호된 엔드포인트
   * JWT 인증이 필요한 엔드포인트입니다.
   * 
   * @return 표준 API 응답
   */
  @GetMapping("/test")
  public ResponseEntity<ApiResponse<Void>> test() {
    return ResponseEntity.ok(
        ApiResponse.success("인증된 사용자만 접근 가능합니다")
    );
  }
  
  // ========== 보안 관련 엔드포인트 ==========
  
  /**
   * 이메일 인증 완료
   * 
   * @param email 인증할 이메일
   * @return 표준 API 응답
   */
  @PostMapping("/verify-email")
  public ResponseEntity<ApiResponse<Void>> verifyEmail(@RequestParam String email) {
    authService.verifyEmail(email);
    return ResponseEntity.ok(
        ApiResponse.success("이메일 인증이 완료되었습니다")
    );
  }
  
  /**
   * 계정 잠금 해제
   * 
   * @param email 잠금 해제할 사용자 이메일
   * @return 표준 API 응답
   */
  @PostMapping("/unlock-account")
  public ResponseEntity<ApiResponse<Void>> unlockAccount(@RequestParam String email) {
    authService.unlockAccount(email);
    return ResponseEntity.ok(
        ApiResponse.success("계정 잠금이 해제되었습니다")
    );
  }
  
  /**
   * 사용자 보안 정보 조회
   * 
   * @param email 사용자 이메일
   * @return 표준 API 응답 (보안 정보 포함)
   */
  @GetMapping("/security-info")
  public ResponseEntity<ApiResponse<AuthService.UserSecurityInfo>> getSecurityInfo(@RequestParam String email) {
    AuthService.UserSecurityInfo securityInfo = authService.getUserSecurityInfo(email);
    return ResponseEntity.ok(
        ApiResponse.success("보안 정보 조회 성공", securityInfo)
    );
  }
  
  /**
   * 계정 상태 변경 (관리자용)
   * 
   * @param email 사용자 이메일
   * @param status 변경할 상태
   * @return 표준 API 응답
   */
  @PostMapping("/change-status")
  public ResponseEntity<ApiResponse<Void>> changeAccountStatus(
      @RequestParam String email,
      @RequestParam User.Status status) {
    authService.changeAccountStatus(email, status);
    return ResponseEntity.ok(
        ApiResponse.success("계정 상태가 변경되었습니다")
    );
  }
  
}

