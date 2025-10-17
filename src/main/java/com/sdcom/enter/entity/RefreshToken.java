package com.sdcom.enter.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Refresh Token 엔티티
 * 
 * 사용자별 Refresh Token을 별도 테이블로 관리
 * - 보안 강화: 토큰과 사용자 정보 분리
 * - 확장성: 토큰별 추가 정보 저장 가능
 * - 관리 용이성: 토큰 무효화, 만료 관리
 */
@Entity
@Table(name = "refresh_tokens")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RefreshToken {
  
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;
  
  // 사용자와의 관계 (외래키)
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "user_id", nullable = false)
  private User user;
  
  // Refresh Token 값
  @Column(name = "token", nullable = false, length = 500)
  private String token;
  
  // 토큰 만료 시간
  @Column(name = "expires_at", nullable = false)
  private LocalDateTime expiresAt;
  
  // 토큰 생성 시간
  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt;
  
  // 토큰 사용 여부 (무효화된 토큰 표시)
  @Column(name = "is_revoked", nullable = false)
  private Boolean isRevoked = false;
  
  // 토큰 사용 시간 (마지막으로 사용된 시간)
  @Column(name = "last_used_at")
  private LocalDateTime lastUsedAt;
  
  // 생성자 (편의용)
  public RefreshToken(User user, String token, LocalDateTime expiresAt) {
    this.user = user;
    this.token = token;
    this.expiresAt = expiresAt;
    this.createdAt = LocalDateTime.now();
    this.isRevoked = false;
  }
  
  // 토큰이 만료되었는지 확인
  public boolean isExpired() {
    return LocalDateTime.now().isAfter(expiresAt);
  }
  
  // 토큰이 유효한지 확인 (만료되지 않고 무효화되지 않음)
  public boolean isValid() {
    return !isExpired() && !isRevoked;
  }
  
  // 토큰 무효화
  public void revoke() {
    this.isRevoked = true;
  }
  
  // 토큰 사용 시간 업데이트
  public void updateLastUsed() {
    this.lastUsedAt = LocalDateTime.now();
  }
  
}
