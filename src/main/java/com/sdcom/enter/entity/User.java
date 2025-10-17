package com.sdcom.enter.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * User 엔티티 - 사용자 정보를 저장하는 엔티티
 * 
 * MySQL 테이블 구조:
 * CREATE TABLE `users` (
 *   `id` bigint NOT NULL AUTO_INCREMENT,
 *   `email` varchar(255) NOT NULL,
 *   `name` varchar(255) DEFAULT NULL,
 *   `password` varchar(255) NOT NULL,
 *   `role` enum('ROLE_ADMIN','ROLE_USER') NOT NULL,
 *   PRIMARY KEY (`id`),
 *   UNIQUE KEY (`email`)
 * ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
 */
@Entity
@Table(name = "users")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {
  
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;
  
  @Column(unique = true, nullable = false)
  private String email;
  
  @Column(nullable = false)
  private String password;
  
  private String name;
  
  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Role role = Role.ROLE_USER;
  
  // 생성 시간
  @Column(name = "created_at", nullable = false)
  private java.time.LocalDateTime createdAt = java.time.LocalDateTime.now();
  
  // 수정 시간
  @Column(name = "updated_at")
  private java.time.LocalDateTime updatedAt;
  
  // 활성 상태
  @Column(name = "is_active", nullable = false)
  private Boolean isActive = true;
  
  // 슈퍼 사용자 여부
  @Column(name = "is_super_user", nullable = false)
  private Boolean isSuperUser = false;
  
  // 이메일 인증 시간
  @Column(name = "email_verified_at")
  private java.time.LocalDateTime emailVerifiedAt;
  
  // 계정 상태
  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false)
  private Status status = Status.PENDING_VERIFICATION;
  
  // 로그인 실패 횟수
  @Column(name = "failed_login_attempts", nullable = false)
  private Integer failedLoginAttempts = 0;
  
  // 계정 잠금 시간
  @Column(name = "account_locked_until")
  private java.time.LocalDateTime accountLockedUntil;
  
  // 마지막 로그인 시간
  @Column(name = "last_login_at")
  private java.time.LocalDateTime lastLoginAt;
  
  // 마지막 로그인 IP
  @Column(name = "last_login_ip", length = 45)
  private String lastLoginIp;
  
  public enum Role {
    ROLE_USER,
    ROLE_ADMIN
  }
  
  public enum Status {
    ACTIVE,                    // 활성
    INACTIVE,                  // 비활성
    SUSPENDED,                 // 정지
    PENDING_VERIFICATION,      // 이메일 인증 대기
    DELETED                    // 삭제됨
  }
  
  // 수정 시간 자동 업데이트
  @PreUpdate
  public void preUpdate() {
    this.updatedAt = java.time.LocalDateTime.now();
  }
  
  // ========== 보안 관련 유틸리티 메서드 ==========
  
  /**
   * 계정이 잠겨있는지 확인
   * 
   * @return 잠겨있으면 true, 아니면 false
   */
  public boolean isAccountLocked() {
    return accountLockedUntil != null && 
           accountLockedUntil.isAfter(java.time.LocalDateTime.now());
  }
  
  /**
   * 이메일이 인증되었는지 확인
   * 
   * @return 인증되었으면 true, 아니면 false
   */
  public boolean isEmailVerified() {
    return emailVerifiedAt != null;
  }
  
  /**
   * 계정이 활성 상태인지 확인
   * 
   * @return 활성 상태이면 true, 아니면 false
   */
  public boolean isAccountActive() {
    return isActive && 
           status == Status.ACTIVE && 
           !isAccountLocked();
  }
  
  /**
   * 로그인 실패 횟수 증가
   */
  public void incrementFailedLoginAttempts() {
    this.failedLoginAttempts++;
    
    // 5회 실패 시 계정 잠금 (30분)
    if (this.failedLoginAttempts >= 5) {
      this.accountLockedUntil = java.time.LocalDateTime.now().plusMinutes(30);
    }
  }
  
  /**
   * 로그인 성공 시 실패 횟수 초기화 및 잠금 해제
   */
  public void resetFailedLoginAttempts() {
    this.failedLoginAttempts = 0;
    this.accountLockedUntil = null;
  }
  
  /**
   * 이메일 인증 완료 처리
   */
  public void markEmailAsVerified() {
    this.emailVerifiedAt = java.time.LocalDateTime.now();
    this.status = Status.ACTIVE;
  }
  
  /**
   * 로그인 정보 업데이트
   * 
   * @param ipAddress 로그인 IP 주소
   */
  public void updateLoginInfo(String ipAddress) {
    this.lastLoginAt = java.time.LocalDateTime.now();
    this.lastLoginIp = ipAddress;
    this.resetFailedLoginAttempts();
  }
  
}
