package com.sdcom.enter.service;

import com.sdcom.enter.dto.AuthResponse;
import com.sdcom.enter.dto.RefreshTokenRequest;
import com.sdcom.enter.dto.SignInRequest;
import com.sdcom.enter.dto.SignUpRequest;
import com.sdcom.enter.dto.TokenResponse;
import com.sdcom.enter.entity.RefreshToken;
import com.sdcom.enter.entity.User;
import com.sdcom.enter.exception.DuplicateEmailException;
import com.sdcom.enter.exception.UserNotFoundException;
import com.sdcom.enter.repository.RefreshTokenRepository;
import com.sdcom.enter.repository.UserRepository;
import com.sdcom.enter.security.CustomUserDetailsService;
import com.sdcom.enter.security.JwtTokenProvider;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
  
  private static final Logger logger = LoggerFactory.getLogger(AuthService.class);
  
  @Autowired
  private UserRepository userRepository;
  
  @Autowired
  private RefreshTokenRepository refreshTokenRepository;
  
  @Autowired
  private PasswordEncoder passwordEncoder;
  
  @Autowired
  private AuthenticationManager authenticationManager;
  
  @Autowired
  private JwtTokenProvider tokenProvider;
  
  @Autowired
  private CustomUserDetailsService customUserDetailsService;
  
  /**
   * 회원가입
   * 
   * @param request 회원가입 요청 정보
   * @throws DuplicateEmailException 이메일이 이미 사용 중인 경우
   */
  @Transactional
  public void signUp(SignUpRequest request) {
    logger.info("회원가입 시도: {}", request.getEmail());
    
    // 이메일 중복 체크
    if (userRepository.existsByEmail(request.getEmail())) {
      throw new DuplicateEmailException("이미 사용 중인 이메일입니다: " + request.getEmail());
    }
    
    // 사용자 생성
    User user = new User();
    user.setEmail(request.getEmail());
    user.setPassword(passwordEncoder.encode(request.getPassword()));
    user.setName(request.getName());
    user.setRole(User.Role.ROLE_USER);
    user.setCreatedAt(java.time.LocalDateTime.now());
    user.setIsActive(true);
    user.setIsSuperUser(false);
    
    userRepository.save(user);
    logger.info("회원가입 완료: {}", request.getEmail());
  }
  
  /**
   * 로그인
   * 
   * @param request 로그인 요청 정보
   * @param clientIp 클라이언트 IP 주소
   * @return JWT 토큰 및 사용자 정보
   * @throws UserNotFoundException 사용자를 찾을 수 없는 경우
   * @throws IllegalArgumentException 계정이 잠겨있거나 비활성화된 경우
   */
  public AuthResponse signIn(SignInRequest request, String clientIp) {
    logger.info("로그인 시도: {} from IP: {}", request.getEmail(), clientIp);
    
    // 사용자 정보 조회 (인증 전에 먼저 확인)
    User user = userRepository.findByEmail(request.getEmail())
        .orElseThrow(() -> new UserNotFoundException("사용자를 찾을 수 없습니다: " + request.getEmail()));
    
    // 계정 상태 확인
    if (!user.isAccountActive()) {
      if (user.isAccountLocked()) {
        logger.warn("잠긴 계정으로 로그인 시도: {} (잠금 해제 시간: {})", 
                   request.getEmail(), user.getAccountLockedUntil());
        throw new IllegalArgumentException("계정이 잠겨있습니다. 잠금 해제 시간: " + user.getAccountLockedUntil());
      }
      
      if (user.getStatus() == User.Status.PENDING_VERIFICATION) {
        logger.warn("이메일 미인증 계정으로 로그인 시도: {}", request.getEmail());
        throw new IllegalArgumentException("이메일 인증이 필요합니다. 이메일을 확인해주세요.");
      }
      
      if (user.getStatus() == User.Status.SUSPENDED) {
        logger.warn("정지된 계정으로 로그인 시도: {}", request.getEmail());
        throw new IllegalArgumentException("정지된 계정입니다. 고객센터에 문의해주세요.");
      }
      
      logger.warn("비활성 계정으로 로그인 시도: {}", request.getEmail());
      throw new IllegalArgumentException("비활성화된 계정입니다.");
    }
    
    Authentication authentication;
    try {
      // 인증 처리
      authentication = authenticationManager.authenticate(
          new UsernamePasswordAuthenticationToken(
              request.getEmail(),
              request.getPassword()
          )
      );    
      logger.info("인증 처리 완료: {}", authentication);
      
      // 로그인 성공 - 로그인 정보 업데이트
      user.updateLoginInfo(clientIp);
      userRepository.save(user);
      logger.info("로그인 성공: {} from IP: {}", request.getEmail(), clientIp);
      
    } catch (Exception e) {
      // 로그인 실패 - 실패 횟수 증가
      user.incrementFailedLoginAttempts();
      userRepository.save(user);
      
      logger.warn("로그인 실패: {} from IP: {} (실패 횟수: {})", 
                 request.getEmail(), clientIp, user.getFailedLoginAttempts());
      
      if (user.isAccountLocked()) {
        throw new IllegalArgumentException("로그인 실패 횟수가 초과되어 계정이 잠겼습니다. 잠금 해제 시간: " + user.getAccountLockedUntil());
      }
      
      throw new IllegalArgumentException("이메일 또는 비밀번호가 올바르지 않습니다.");
    }
    
    // Access Token 생성
    String accessToken = tokenProvider.generateAccessToken(authentication);
    
    // Refresh Token 생성
    String refreshTokenValue = tokenProvider.generateRefreshToken(user.getEmail());
    java.time.LocalDateTime refreshTokenExpiry = tokenProvider.getRefreshTokenExpiry();

    logger.info("Refresh Token 생성 완료: {}", refreshTokenValue);
    logger.info("Refresh Token 만료 시간: {}", refreshTokenExpiry);
    
    // 기존 Refresh Token들 무효화 (보안 강화)
    refreshTokenRepository.revokeAllByUser(user);
    logger.info("기존 Refresh Token들 무효화 완료");

    // 새로운 Refresh Token을 별도 테이블에 저장
    RefreshToken refreshToken = new RefreshToken(user, refreshTokenValue, refreshTokenExpiry);
    refreshTokenRepository.save(refreshToken);
    logger.info("새로운 Refresh Token 저장 완료: {}", refreshToken.getId());

    logger.info("로그인 성공: {}", request.getEmail());
    return new AuthResponse(accessToken, refreshTokenValue, "Bearer", user.getEmail(), user.getName());
  }
  
  /**
   * Refresh Token을 사용하여 새로운 Access Token 발급
   * 
   * @param request Refresh Token 요청 정보
   * @return 새로운 Access Token과 Refresh Token
   * @throws UserNotFoundException 사용자를 찾을 수 없는 경우
   */
  @Transactional
  public TokenResponse refreshToken(RefreshTokenRequest request) {
    logger.info("Refresh Token 갱신 시도");
    
    try {
      // Refresh Token 유효성 검증
      if (!tokenProvider.validateRefreshToken(request.getRefreshToken())) {
        logger.error("유효하지 않은 Refresh Token: {}", request.getRefreshToken().substring(0, 20) + "...");
        throw new IllegalArgumentException("유효하지 않은 Refresh Token입니다");
      }
      logger.info("Refresh Token 유효성 검증 통과");
    
      // 데이터베이스에서 유효한 Refresh Token 조회
      RefreshToken refreshToken = refreshTokenRepository.findByToken(request.getRefreshToken(), java.time.LocalDateTime.now())
          .orElseThrow(() -> new IllegalArgumentException("저장된 Refresh Token을 찾을 수 없습니다"));
      logger.info("Refresh Token 조회 성공");
      
      // Refresh Token 유효성 확인 (만료, 무효화 여부)
      if (!refreshToken.isValid()) {
        logger.error("Refresh Token이 유효하지 않습니다. 만료: {}, 무효화: {}", 
            refreshToken.isExpired(), refreshToken.getIsRevoked());
        throw new IllegalArgumentException("Refresh Token이 유효하지 않습니다");
      }
      logger.info("Refresh Token 유효성 확인 완료");
      
      // 사용자 정보 가져오기
      User user = refreshToken.getUser();
      logger.info("사용자 정보 조회: {}", user.getEmail());
      
      // 새로운 Access Token 생성 (로그인과 동일한 방식)
      // CustomUserDetailsService를 사용해서 UserDetails 객체 생성
      org.springframework.security.core.userdetails.UserDetails userDetails = 
          customUserDetailsService.loadUserByUsername(user.getEmail());
      
      Authentication authentication = new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
          userDetails, 
          null, 
          userDetails.getAuthorities()
      );
      String newAccessToken = tokenProvider.generateAccessToken(authentication);
      logger.info("새로운 Access Token 생성 완료");
      
      // 기존 Refresh Token 무효화
      refreshToken.revoke();
      refreshTokenRepository.save(refreshToken);
      logger.info("기존 Refresh Token 무효화 완료");
      
      // 새로운 Refresh Token 생성 (보안 강화)
      String newRefreshTokenValue = tokenProvider.generateRefreshToken(user.getEmail());
      java.time.LocalDateTime newRefreshTokenExpiry = tokenProvider.getRefreshTokenExpiry();
      
      RefreshToken newRefreshToken = new RefreshToken(user, newRefreshTokenValue, newRefreshTokenExpiry);
      refreshTokenRepository.save(newRefreshToken);
      logger.info("새로운 Refresh Token 저장 완료");
      
      logger.info("Refresh Token 갱신 성공: {}", user.getEmail());
      return new TokenResponse(newAccessToken, newRefreshTokenValue, "Bearer");
      
    } catch (Exception e) {
      logger.error("Refresh Token 갱신 중 오류 발생: ", e);
      throw e;
    }
  }
  
  /**
   * 로그아웃 - Refresh Token 무효화
   * 
   * @param userEmail 사용자 이메일
   */
  @Transactional
  public void logout(String userEmail) {
    logger.info("로그아웃 처리: {}", userEmail);
    
    User user = userRepository.findByEmail(userEmail)
        .orElseThrow(() -> new UserNotFoundException("사용자를 찾을 수 없습니다: " + userEmail));
    
    // 사용자의 모든 Refresh Token 무효화
    refreshTokenRepository.revokeAllByUser(user);
    
    logger.info("로그아웃 완료: {}", userEmail);
  }
  
  /**
   * 만료된 Refresh Token들 정리 (스케줄러에서 호출)
   */
  @Transactional
  public void cleanupExpiredTokens() {
    logger.info("만료된 Refresh Token 정리 시작");
    
    refreshTokenRepository.deleteExpiredTokens(java.time.LocalDateTime.now());
    
    logger.info("만료된 Refresh Token 정리 완료");
  }
  
  // ========== 이메일 인증 관련 메서드 ==========
  
  /**
   * 이메일 인증 완료 처리
   * 
   * @param email 인증할 이메일
   * @throws UserNotFoundException 사용자를 찾을 수 없는 경우
   */
  @Transactional
  public void verifyEmail(String email) {
    logger.info("이메일 인증 처리: {}", email);
    
    User user = userRepository.findByEmail(email)
        .orElseThrow(() -> new UserNotFoundException("사용자를 찾을 수 없습니다: " + email));
    
    if (user.isEmailVerified()) {
      logger.info("이미 인증된 이메일: {}", email);
      return;
    }
    
    user.markEmailAsVerified();
    userRepository.save(user);
    
    logger.info("이메일 인증 완료: {}", email);
  }
  
  /**
   * 계정 잠금 해제
   * 
   * @param email 잠금 해제할 사용자 이메일
   * @throws UserNotFoundException 사용자를 찾을 수 없는 경우
   */
  @Transactional
  public void unlockAccount(String email) {
    logger.info("계정 잠금 해제: {}", email);
    
    User user = userRepository.findByEmail(email)
        .orElseThrow(() -> new UserNotFoundException("사용자를 찾을 수 없습니다: " + email));
    
    user.resetFailedLoginAttempts();
    userRepository.save(user);
    
    logger.info("계정 잠금 해제 완료: {}", email);
  }
  
  /**
   * 계정 상태 변경
   * 
   * @param email 사용자 이메일
   * @param status 변경할 상태
   * @throws UserNotFoundException 사용자를 찾을 수 없는 경우
   */
  @Transactional
  public void changeAccountStatus(String email, User.Status status) {
    logger.info("계정 상태 변경: {} -> {}", email, status);
    
    User user = userRepository.findByEmail(email)
        .orElseThrow(() -> new UserNotFoundException("사용자를 찾을 수 없습니다: " + email));
    
    user.setStatus(status);
    userRepository.save(user);
    
    logger.info("계정 상태 변경 완료: {} -> {}", email, status);
  }
  
  /**
   * 사용자 보안 정보 조회
   * 
   * @param email 사용자 이메일
   * @return 보안 정보
   * @throws UserNotFoundException 사용자를 찾을 수 없는 경우
   */
  public UserSecurityInfo getUserSecurityInfo(String email) {
    User user = userRepository.findByEmail(email)
        .orElseThrow(() -> new UserNotFoundException("사용자를 찾을 수 없습니다: " + email));
    
    return new UserSecurityInfo(
        user.getEmail(),
        user.getStatus(),
        user.isEmailVerified(),
        user.getFailedLoginAttempts(),
        user.getAccountLockedUntil(),
        user.getLastLoginAt(),
        user.getLastLoginIp()
    );
  }
  
  /**
   * 사용자 보안 정보 DTO
   */
  public static class UserSecurityInfo {
    private String email;
    private User.Status status;
    private boolean emailVerified;
    private Integer failedLoginAttempts;
    private java.time.LocalDateTime accountLockedUntil;
    private java.time.LocalDateTime lastLoginAt;
    private String lastLoginIp;
    
    public UserSecurityInfo(String email, User.Status status, boolean emailVerified,
                           Integer failedLoginAttempts, java.time.LocalDateTime accountLockedUntil,
                           java.time.LocalDateTime lastLoginAt, String lastLoginIp) {
      this.email = email;
      this.status = status;
      this.emailVerified = emailVerified;
      this.failedLoginAttempts = failedLoginAttempts;
      this.accountLockedUntil = accountLockedUntil;
      this.lastLoginAt = lastLoginAt;
      this.lastLoginIp = lastLoginIp;
    }
    
    // Getters
    public String getEmail() { return email; }
    public User.Status getStatus() { return status; }
    public boolean isEmailVerified() { return emailVerified; }
    public Integer getFailedLoginAttempts() { return failedLoginAttempts; }
    public java.time.LocalDateTime getAccountLockedUntil() { return accountLockedUntil; }
    public java.time.LocalDateTime getLastLoginAt() { return lastLoginAt; }
    public String getLastLoginIp() { return lastLoginIp; }
  }
  
}

