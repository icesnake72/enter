package com.sdcom.enter.repository;

import com.sdcom.enter.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;

/**
 * UserRepository JPA 테스트
 */
@DataJpaTest
class UserRepositoryTest {
  
  @Autowired
  private TestEntityManager entityManager;
  
  @Autowired
  private UserRepository userRepository;
  
  @BeforeEach
  void setUp() {
    userRepository.deleteAll();
  }
  
  @Test
  @DisplayName("사용자 저장 및 조회 성공")
  void saveAndFind_Success() {
    // Given
    User user = new User();
    user.setEmail("test@example.com");
    user.setPassword("encrypted_password");
    user.setName("테스트 사용자");
    user.setRole(User.Role.ROLE_USER);
    
    // When
    User savedUser = userRepository.save(user);
    entityManager.flush();
    entityManager.clear();
    
    Optional<User> foundUser = userRepository.findByEmail("test@example.com");
    
    // Then
    assertThat(savedUser.getId()).isNotNull();
    assertThat(foundUser).isPresent();
    assertThat(foundUser.get().getEmail()).isEqualTo("test@example.com");
    assertThat(foundUser.get().getName()).isEqualTo("테스트 사용자");
    assertThat(foundUser.get().getRole()).isEqualTo(User.Role.ROLE_USER);
  }
  
  @Test
  @DisplayName("이메일로 사용자 조회 - 존재하지 않는 경우")
  void findByEmail_NotFound() {
    // When
    Optional<User> foundUser = userRepository.findByEmail("notexist@example.com");
    
    // Then
    assertThat(foundUser).isEmpty();
  }
  
  @Test
  @DisplayName("이메일 존재 여부 확인 - 존재하는 경우")
  void existsByEmail_Exists_ReturnsTrue() {
    // Given
    User user = new User();
    user.setEmail("exists@example.com");
    user.setPassword("password");
    user.setName("존재하는 사용자");
    user.setRole(User.Role.ROLE_USER);
    userRepository.save(user);
    entityManager.flush();
    
    // When
    boolean exists = userRepository.existsByEmail("exists@example.com");
    
    // Then
    assertThat(exists).isTrue();
  }
  
  @Test
  @DisplayName("이메일 존재 여부 확인 - 존재하지 않는 경우")
  void existsByEmail_NotExists_ReturnsFalse() {
    // When
    boolean exists = userRepository.existsByEmail("notexists@example.com");
    
    // Then
    assertThat(exists).isFalse();
  }
  
  @Test
  @DisplayName("이메일 유니크 제약 조건 테스트")
  void saveUser_DuplicateEmail_ThrowsException() {
    // Given
    User user1 = new User();
    user1.setEmail("unique@example.com");
    user1.setPassword("password1");
    user1.setName("사용자1");
    user1.setRole(User.Role.ROLE_USER);
    userRepository.save(user1);
    entityManager.flush();
    
    User user2 = new User();
    user2.setEmail("unique@example.com");  // 같은 이메일
    user2.setPassword("password2");
    user2.setName("사용자2");
    user2.setRole(User.Role.ROLE_USER);
    
    // When & Then
    assertThatThrownBy(() -> {
      userRepository.save(user2);
      entityManager.flush();
    }).hasMessageContaining("unique");  // 유니크 제약 조건 위반
  }
  
  @Test
  @DisplayName("여러 사용자 저장 및 카운트")
  void saveMultipleUsers_Count() {
    // Given
    User user1 = createUser("user1@example.com", "사용자1");
    User user2 = createUser("user2@example.com", "사용자2");
    User user3 = createUser("user3@example.com", "사용자3");
    
    // When
    userRepository.save(user1);
    userRepository.save(user2);
    userRepository.save(user3);
    entityManager.flush();
    
    // Then
    assertThat(userRepository.count()).isEqualTo(3);
  }
  
  @Test
  @DisplayName("사용자 삭제 테스트")
  void deleteUser_Success() {
    // Given
    User user = createUser("delete@example.com", "삭제될 사용자");
    User savedUser = userRepository.save(user);
    entityManager.flush();
    
    // When
    userRepository.delete(savedUser);
    entityManager.flush();
    
    // Then
    assertThat(userRepository.existsByEmail("delete@example.com")).isFalse();
    assertThat(userRepository.count()).isEqualTo(0);
  }
  
  @Test
  @DisplayName("관리자 역할 사용자 저장")
  void saveAdminUser_Success() {
    // Given
    User adminUser = new User();
    adminUser.setEmail("admin@example.com");
    adminUser.setPassword("admin_password");
    adminUser.setName("관리자");
    adminUser.setRole(User.Role.ROLE_ADMIN);
    
    // When
    userRepository.save(adminUser);
    entityManager.flush();
    entityManager.clear();
    
    Optional<User> foundUser = userRepository.findByEmail("admin@example.com");
    
    // Then
    assertThat(foundUser).isPresent();
    assertThat(foundUser.get().getRole()).isEqualTo(User.Role.ROLE_ADMIN);
  }
  
  // 헬퍼 메서드
  private User createUser(String email, String name) {
    User user = new User();
    user.setEmail(email);
    user.setPassword("password123");
    user.setName(name);
    user.setRole(User.Role.ROLE_USER);
    return user;
  }
  
}

