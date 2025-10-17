package com.sdcom.enter.repository;

import com.sdcom.enter.entity.RefreshToken;
import com.sdcom.enter.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Refresh Token Repository
 * 
 * Refresh Token 관련 데이터베이스 작업을 담당
 */
@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
  
  /**
   * 토큰 값으로 유효한 Refresh Token 조회
   * 
   * @param token 토큰 값
   * @return 유효한 Refresh Token (존재하지 않으면 Optional.empty())
   */
  @Query("SELECT rt FROM RefreshToken rt WHERE rt.token = :token AND rt.isRevoked = false AND rt.expiresAt > :now")
  Optional<RefreshToken> findByToken(@Param("token") String token, @Param("now") LocalDateTime now);
  
  /**
   * 사용자별 유효한 Refresh Token 조회
   * 
   * @param user 사용자
   * @return 유효한 Refresh Token (존재하지 않으면 Optional.empty())
   */
  @Query("SELECT rt FROM RefreshToken rt WHERE rt.user = :user AND rt.isRevoked = false AND rt.expiresAt > :now")
  Optional<RefreshToken> findValidByUser(@Param("user") User user, @Param("now") LocalDateTime now);
  
  /**
   * 사용자의 모든 Refresh Token 무효화
   * 
   * @param user 사용자
   */
  @Modifying(clearAutomatically = true)
  @Transactional
  @Query("UPDATE RefreshToken rt SET rt.isRevoked = true WHERE rt.user = :user AND rt.isRevoked = false")
  void revokeAllByUser(@Param("user") User user);
  
  /**
   * 만료된 토큰들 삭제
   * 
   * @param now 현재 시간
   */
  @Modifying(clearAutomatically = true)
  @Transactional
  @Query("DELETE FROM RefreshToken rt WHERE rt.expiresAt < :now")
  void deleteExpiredTokens(@Param("now") LocalDateTime now);
  
  /**
   * 사용자의 특정 토큰 무효화
   * 
   * @param user 사용자
   * @param token 토큰 값
   */
  @Modifying(clearAutomatically = true)
  @Transactional
  @Query("UPDATE RefreshToken rt SET rt.isRevoked = true WHERE rt.user = :user AND rt.token = :token")
  void revokeByUserAndToken(@Param("user") User user, @Param("token") String token);
  
  /**
   * 사용자의 토큰 개수 조회 (활성 상태)
   * 
   * @param user 사용자
   * @return 활성 토큰 개수
   */
  @Query("SELECT COUNT(rt) FROM RefreshToken rt WHERE rt.user = :user AND rt.isRevoked = false AND rt.expiresAt > :now")
  long countValidTokensByUser(@Param("user") User user, @Param("now") LocalDateTime now);
  
}
