package com.sdcom.enter.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {
  
  @Autowired
  private CustomUserDetailsService userDetailsService;
  
  @Autowired
  private JwtAuthenticationFilter jwtAuthenticationFilter;
  
  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }
  
  // DaoAuthenticationProvider를 생성자 주입 방식으로 생성
  @Bean
  public DaoAuthenticationProvider authenticationProvider() {
    DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider(userDetailsService);
    authProvider.setPasswordEncoder(passwordEncoder());
    return authProvider;
  }
  
  @Bean
  public AuthenticationManager authenticationManager(
      AuthenticationConfiguration authConfig
  ) throws Exception {
    return authConfig.getAuthenticationManager();
  }
  
  @Bean
  public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http
        .csrf(csrf -> csrf.disable())
        .cors(cors -> cors.disable())
        .sessionManagement(session -> 
            session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
        )
        .authorizeHttpRequests(auth -> auth
            // 공개 엔드포인트 (인증 불필요)
            .requestMatchers("/api/auth/signup").permitAll()
            .requestMatchers("/api/auth/signin").permitAll()
            .requestMatchers("/api/auth/refresh").permitAll()  // Refresh Token 엔드포인트
            .requestMatchers("/api/auth/verify-email").permitAll()  // 이메일 인증 엔드포인트
            .requestMatchers("/api/auth/unlock-account").permitAll()  // 계정 잠금 해제 엔드포인트
            .requestMatchers("/api/auth/security-info").permitAll()  // 보안 정보 조회 엔드포인트
            .requestMatchers("/h2-console/**").permitAll()
            .requestMatchers("/error").permitAll()
            // 나머지 모든 요청은 인증 필요
            .anyRequest().authenticated()
        )
        .authenticationProvider(authenticationProvider())
        .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
        .exceptionHandling(exceptions -> exceptions
            .authenticationEntryPoint((request, response, authException) -> {
              response.sendError(401, "Unauthorized");
            })
        );
    
    return http.build();
  }
  
}

