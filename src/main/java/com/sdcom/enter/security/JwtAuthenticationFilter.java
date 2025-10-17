package com.sdcom.enter.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * JWT 인증 필터
 * 
 * 역할:
 * - 매 HTTP 요청마다 실행되어 JWT 토큰을 검증
 * - 유효한 토큰이 있으면 SecurityContext에 인증 정보 설정
 * - 이후 컨트롤러에서 인증된 사용자 정보를 사용할 수 있게 함
 * 
 * 실행 순서:
 * 1. shouldNotFilter() - 이 필터를 건너뛸지 판단
 * 2. doFilterInternal() - 실제 JWT 검증 및 인증 처리
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
  
  private static final Logger logger = LoggerFactory.getLogger(JwtAuthenticationFilter.class);
  
  // JWT 토큰 생성 및 검증을 담당하는 컴포넌트
  @Autowired
  private JwtTokenProvider tokenProvider;
  
  // 사용자 정보를 로드하는 서비스
  @Autowired
  private UserDetailsService userDetailsService;
  
  /**
   * 이 필터를 실행하지 않을 경로를 결정
   * 
   * 실행 시점: 매 요청마다 doFilterInternal() 실행 전에 먼저 호출됨
   * 
   * @param request HTTP 요청 객체
   * @return true: 필터 건너뜀 (doFilterInternal 실행 안 함)
   *         false: 필터 실행 (doFilterInternal 실행)
   */
  @Override
  protected boolean shouldNotFilter(@NonNull HttpServletRequest request) throws ServletException {
    String path = request.getRequestURI();
    
    // 공개 엔드포인트는 JWT 검증 불필요 → 필터 건너뜀
    // - 회원가입: 계정이 없는 상태에서 접근하므로 토큰 없음
    // - 로그인: 토큰을 발급받기 위해 접근하므로 토큰 없음
    // - Refresh Token: 토큰 갱신을 위해 접근하므로 Access Token 없음
    // - 에러: 에러 처리 엔드포인트
    return path.equals("/api/auth/signup") || 
           path.equals("/api/auth/signin") ||
           path.equals("/api/auth/refresh") ||
           path.equals("/error");
  }
  
  /**
   * JWT 토큰 검증 및 인증 처리를 수행하는 핵심 메서드
   * 
   * 실행 시점: 
   * - shouldNotFilter()가 false를 반환한 모든 요청에 대해 실행
   * - 즉, 보호된 리소스에 접근할 때마다 실행
   * 
   * 주요 작업:
   * 1. HTTP 헤더에서 JWT 토큰 추출
   * 2. 토큰 유효성 검증 (서명, 만료 시간 등)
   * 3. 토큰에서 사용자 이메일 추출
   * 4. 사용자 정보 로드 (패스워드 제외)
   * 5. SecurityContext에 인증 정보 설정
   * 
   * 왜 패스워드를 로드하지 않나?
   * - JWT 토큰 자체가 "이미 로그인 시 패스워드를 검증했다"는 증명서
   * - 토큰이 유효하면 다시 패스워드를 확인할 필요 없음
   * - 패스워드는 로그인할 때 한 번만 검증 (AuthService.signIn)
   * 
   * @param request HTTP 요청 객체
   * @param response HTTP 응답 객체
   * @param filterChain 다음 필터로 요청을 전달하기 위한 체인
   */
  @Override
  protected void doFilterInternal(
      @NonNull HttpServletRequest request,
      @NonNull HttpServletResponse response,
      @NonNull FilterChain filterChain
  ) throws ServletException, IOException {
    
    try {
      // ========== Step 1: JWT 토큰 추출 ==========
      // Authorization 헤더에서 "Bearer eyJhbGc..." 형태의 토큰 추출
      String jwt = getJwtFromRequest(request);
      
      // ========== Step 2: 토큰 검증 및 인증 처리 ==========
      // 토큰이 존재하고 유효한 경우에만 인증 처리
      if (StringUtils.hasText(jwt) && tokenProvider.validateToken(jwt)) {
        
        // Step 2-1: 토큰에서 사용자 이메일 추출
        // JWT payload에 저장된 subject(이메일) 가져오기
        String userEmail = tokenProvider.getUserEmailFromToken(jwt);
        
        // Step 2-2: 데이터베이스에서 사용자 정보 로드
        // 주의: 패스워드는 이미 로그인 시 검증했으므로 여기서는 불필요
        // UserDetails에는 이메일, 권한(role) 등의 정보만 필요
        UserDetails userDetails = userDetailsService.loadUserByUsername(userEmail);
        
        // Step 2-3: Spring Security의 인증 토큰 객체 생성
        // 이 객체가 "현재 요청은 인증되었다"는 것을 나타냄
        UsernamePasswordAuthenticationToken authentication = 
            new UsernamePasswordAuthenticationToken(
                userDetails,              // principal: 인증된 사용자 정보
                null,                     // credentials: 패스워드 (JWT 인증에서는 불필요, null)
                userDetails.getAuthorities()  // authorities: 사용자 권한 (ROLE_USER, ROLE_ADMIN 등)
            );
        
        // Step 2-4: 요청의 세부 정보 설정 (IP 주소, 세션 ID 등)
        // 감사 로그나 보안 추적에 유용
        authentication.setDetails(
            new WebAuthenticationDetailsSource().buildDetails(request)
        );
        
        // Step 2-5: SecurityContext에 인증 정보 저장 ★★★ 가장 중요 ★★★
        // 이 한 줄로 Spring Security는 "이 요청은 인증되었다"고 인식
        // 이후 @AuthenticationPrincipal, SecurityContextHolder 등으로 사용자 정보 접근 가능
        SecurityContextHolder.getContext().setAuthentication(authentication);
        
        logger.debug("JWT 인증 성공: {}", userEmail);
      } else {
        // 토큰이 없거나 유효하지 않은 경우
        // 로그만 남기고 다음 필터로 진행
        // SecurityContext에 인증 정보가 없으므로 후속 필터나 컨트롤러에서 접근 거부됨
        logger.debug("JWT 토큰이 없거나 유효하지 않음");
      }
      
    } catch (Exception ex) {
      // 예외 발생 시 로그만 남기고 계속 진행
      // SecurityContext에 인증 정보가 설정되지 않아 자연스럽게 접근 거부됨
      
      logger.error("인증 설정 중 오류 발생", ex);
    }
    
    // ========== Step 3: 다음 필터로 요청 전달 ==========
    // 인증 성공 여부와 관계없이 항상 다음 필터로 진행
    // 인증이 필요한 경우 후속 필터(AuthorizationFilter)에서 차단됨
    filterChain.doFilter(request, response);
  }
  
  /**
   * HTTP 요청 헤더에서 JWT 토큰을 추출하는 헬퍼 메서드
   * 
   * Authorization 헤더 형식: "Bearer eyJhbGciOiJIUzUxMiJ9..."
   * 
   * @param request HTTP 요청 객체
   * @return JWT 토큰 문자열 (Bearer 접두사 제거) 또는 null
   */
  private String getJwtFromRequest(HttpServletRequest request) {
    // Authorization 헤더 값 가져오기
    // 예: "Bearer eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJ0ZXN0QGV4YW1wbGUuY29tIiwiaWF0IjoxNjk..."
    String bearerToken = request.getHeader("Authorization");
    
    // 헤더 값이 존재하고 "Bearer "로 시작하는지 확인
    if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
      // "Bearer " 접두사 제거 (7글자)
      // "Bearer eyJhbG..." → "eyJhbG..."
      return bearerToken.substring(7);
    }
    
    // 헤더가 없거나 형식이 잘못된 경우 null 반환
    return null;
  }
  
}

