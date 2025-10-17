package com.sdcom.enter.security;

import com.sdcom.enter.entity.User;
import com.sdcom.enter.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collections;

/**
 * 사용자 인증 정보를 로드하는 서비스
 * 
 * 역할:
 * - 이메일을 기반으로 사용자 정보를 조회
 * - Spring Security가 인증에 사용할 UserDetails 객체 반환
 * - JWT 인증 시 사용자 권한 정보 제공
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {
  
  @Autowired
  private UserRepository userRepository;
  
  /**
   * 이메일을 기반으로 사용자 인증 정보를 로드
   * 
   * @param email 사용자 이메일 (username 대신 이메일 사용)
   * @return Spring Security가 사용할 UserDetails 객체
   * @throws UsernameNotFoundException 사용자를 찾을 수 없는 경우
   */
  @Override
  public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
    // 데이터베이스에서 사용자 엔티티 조회
    User user = userRepository.findByEmail(email)
        .orElseThrow(() -> new UsernameNotFoundException("사용자를 찾을 수 없습니다: " + email));
    
    // Spring Security의 UserDetails 구현체 생성
    // 주의: org.springframework.security.core.userdetails.User 사용
    // (프로젝트의 User 엔티티와 이름이 같아서 풀 패키지명 사용)
    return new org.springframework.security.core.userdetails.User(
        user.getEmail(),                    // username: 이메일 사용
        user.getPassword(),                 // password: 암호화된 패스워드
        Collections.singletonList(          // authorities: 사용자 권한
            new SimpleGrantedAuthority(user.getRole().name())
        )
    );
  }
  
}

