# 테스트 가이드

## 📚 테스트 구조

### 작성된 테스트 클래스

```
src/test/java/com/sdcom/enter/
├── controller/
│   └── AuthControllerTest.java          # 8개 테스트
├── service/
│   └── AuthServiceTest.java             # 8개 테스트
├── security/
│   └── JwtTokenProviderTest.java        # 7개 테스트
└── repository/
    └── UserRepositoryTest.java          # 7개 테스트
```

**총 30개 테스트 케이스** ✅

---

## 🧪 테스트 실행 방법

### 전체 테스트 실행

```bash
./gradlew test
```

### 특정 테스트 클래스만 실행

```bash
# AuthController 테스트만
./gradlew test --tests AuthControllerTest

# AuthService 테스트만
./gradlew test --tests AuthServiceTest

# JwtTokenProvider 테스트만
./gradlew test --tests JwtTokenProviderTest

# UserRepository 테스트만
./gradlew test --tests UserRepositoryTest
```

### 특정 테스트 메서드만 실행

```bash
# 회원가입 성공 테스트만
./gradlew test --tests AuthControllerTest.signUp_Success

# 로그인 테스트만
./gradlew test --tests AuthServiceTest.signIn_Success
```

### 테스트 리포트 확인

```bash
# HTML 리포트 열기 (macOS)
open build/reports/tests/test/index.html

# 또는 브라우저에서
# file:///Users/eunbumkim/Documents/Projects/sdcom/enter/build/reports/tests/test/index.html
```

---

## 📊 테스트 클래스별 상세 내용

### 1. AuthControllerTest (통합 테스트)

**테스트 대상**: REST API 엔드포인트

| # | 테스트 이름 | 검증 내용 |
|---|-----------|----------|
| 1 | 회원가입 성공 | 정상 회원가입 처리 및 200 OK 응답 |
| 2 | 이메일 중복 시 회원가입 실패 | 409 Conflict 응답 및 에러 메시지 |
| 3 | 이메일 형식 오류 | 400 Bad Request 및 유효성 검증 에러 |
| 4 | 비밀번호 길이 부족 | 400 Bad Request 및 에러 메시지 |
| 5 | 필수 필드 누락 | 400 Bad Request 및 모든 필드 에러 |
| 6 | 로그인 성공 | JWT 토큰 발급 및 사용자 정보 반환 |
| 7 | 잘못된 비밀번호 로그인 | 401 Unauthorized 응답 |
| 8 | 존재하지 않는 사용자 로그인 | 401 Unauthorized 응답 |

**사용 기술:**
- `@SpringBootTest`: 전체 컨텍스트 로드
- `@AutoConfigureMockMvc`: MockMvc 자동 설정
- `MockMvc`: HTTP 요청 시뮬레이션
- `@Transactional`: 각 테스트 후 롤백

---

### 2. AuthServiceTest (서비스 계층 테스트)

**테스트 대상**: 비즈니스 로직

| # | 테스트 이름 | 검증 내용 |
|---|-----------|----------|
| 1 | 회원가입 성공 | 사용자 저장 및 비밀번호 암호화 확인 |
| 2 | 이메일 중복 시 예외 발생 | DuplicateEmailException 발생 |
| 3 | 로그인 성공 및 JWT 발급 | JWT 토큰 생성 및 형식 확인 |
| 4 | 잘못된 비밀번호 로그인 | BadCredentialsException 발생 |
| 5 | 존재하지 않는 사용자 로그인 | BadCredentialsException 발생 |
| 6 | 비밀번호 암호화 검증 | BCrypt 암호화 형식 확인 |
| 7 | 여러 사용자 회원가입 | 다수 사용자 동시 처리 |

**검증 항목:**
- ✅ 비밀번호 BCrypt 암호화 (`$2a$`로 시작)
- ✅ JWT 토큰 형식 (점으로 구분된 3개 파트)
- ✅ 사용자 역할 자동 할당 (ROLE_USER)
- ✅ 예외 타입 및 메시지

---

### 3. JwtTokenProviderTest (JWT 처리 테스트)

**테스트 대상**: JWT 토큰 생성 및 검증

| # | 테스트 이름 | 검증 내용 |
|---|-----------|----------|
| 1 | JWT 토큰 생성 성공 | 토큰 생성 및 3개 파트 구조 |
| 2 | 토큰에서 이메일 추출 | 정확한 이메일 추출 |
| 3 | 유효한 토큰 검증 | 정상 토큰 검증 통과 |
| 4 | 잘못된 형식 토큰 검증 | 검증 실패 (false 반환) |
| 5 | 빈 토큰 검증 | 검증 실패 (false 반환) |
| 6 | null 토큰 검증 | 검증 실패 (false 반환) |
| 7 | 토큰 일관성 테스트 | 같은 사용자도 다른 토큰 생성 (iat 차이) |

**검증 항목:**
- ✅ JWT 토큰 구조 (header.payload.signature)
- ✅ 토큰 유효성 검증
- ✅ 이메일 추출 정확성
- ✅ 에러 처리 (잘못된 토큰, null, 빈 문자열)

---

### 4. UserRepositoryTest (저장소 계층 테스트)

**테스트 대상**: JPA Repository 및 데이터베이스 작업

| # | 테스트 이름 | 검증 내용 |
|---|-----------|----------|
| 1 | 사용자 저장 및 조회 | 정상 CRUD 작업 |
| 2 | 존재하지 않는 사용자 조회 | Optional.empty() 반환 |
| 3 | 이메일 존재 여부 확인 (존재) | existsByEmail true |
| 4 | 이메일 존재 여부 확인 (없음) | existsByEmail false |
| 5 | 이메일 유니크 제약 조건 | 중복 이메일 저장 시 예외 |
| 6 | 여러 사용자 저장 및 카운트 | count() 메서드 검증 |
| 7 | 사용자 삭제 | delete() 메서드 검증 |
| 8 | 관리자 역할 사용자 저장 | ROLE_ADMIN 저장 및 조회 |

**사용 기술:**
- `@DataJpaTest`: JPA 테스트 전용 컨텍스트
- `TestEntityManager`: 테스트용 EntityManager
- 트랜잭션 자동 롤백

---

## 📈 테스트 커버리지

### 계층별 테스트

| 계층 | 테스트 클래스 | 테스트 개수 | 상태 |
|------|-------------|-----------|------|
| **Controller** | AuthControllerTest | 8개 | ✅ |
| **Service** | AuthServiceTest | 7개 | ✅ |
| **Security** | JwtTokenProviderTest | 7개 | ✅ |
| **Repository** | UserRepositoryTest | 8개 | ✅ |
| **총계** | 4개 클래스 | **30개** | ✅ |

### 기능별 테스트

| 기능 | 테스트 케이스 | 상태 |
|------|-------------|------|
| **회원가입** | 성공, 이메일 중복, 유효성 검증 | ✅ |
| **로그인** | 성공, 실패 (비밀번호, 사용자 없음) | ✅ |
| **JWT 생성** | 토큰 생성, 구조 검증 | ✅ |
| **JWT 검증** | 유효/무효 토큰, 에러 처리 | ✅ |
| **JWT 파싱** | 이메일 추출 | ✅ |
| **비밀번호 암호화** | BCrypt 암호화 검증 | ✅ |
| **데이터베이스** | CRUD, 제약조건 | ✅ |

---

## 🎯 테스트 실행 예시

### 전체 테스트 실행

```bash
$ ./gradlew test

BUILD SUCCESSFUL in 10s
```

### 테스트 결과 확인

```bash
# 콘솔 출력으로 확인
./gradlew test --info

# HTML 리포트 열기
open build/reports/tests/test/index.html
```

---

## 💡 테스트 작성 가이드

### AssertJ 사용 (권장)

```java
// Given-When-Then 패턴
@Test
@DisplayName("테스트 설명")
void testMethod() {
  // Given - 테스트 데이터 준비
  SignUpRequest request = new SignUpRequest("test@example.com", "password123", "테스트");
  
  // When - 테스트 실행
  authService.signUp(request);
  
  // Then - 결과 검증
  assertThat(userRepository.existsByEmail("test@example.com")).isTrue();
}
```

### MockMvc 사용

```java
// HTTP 요청 시뮬레이션
mockMvc.perform(post("/api/auth/signup")
        .contentType(MediaType.APPLICATION_JSON)
        .content(objectMapper.writeValueAsString(request)))
    .andDo(print())  // 요청/응답 출력
    .andExpect(status().isOk())
    .andExpect(jsonPath("$.message").exists());
```

### 예외 테스트

```java
// 예외 발생 검증
assertThatThrownBy(() -> authService.signIn(request))
    .isInstanceOf(BadCredentialsException.class)
    .hasMessageContaining("비밀번호");
```

---

## 🚀 CI/CD 통합

### GitHub Actions 예시

```yaml
name: Java CI

on: [push, pull_request]

jobs:
  build:
    runs-on: ubuntu-latest
    
    steps:
    - uses: actions/checkout@v3
    - name: Set up JDK 17
      uses: actions/setup-java@v3
      with:
        java-version: '17'
        distribution: 'temurin'
    
    - name: Grant execute permission for gradlew
      run: chmod +x gradlew
    
    - name: Build with Gradle
      run: ./gradlew build
    
    - name: Run tests
      run: ./gradlew test
    
    - name: Publish Test Report
      uses: mikepenz/action-junit-report@v3
      if: always()
      with:
        report_paths: '**/build/test-results/test/TEST-*.xml'
```

---

## 📝 테스트 명명 규칙

### 메서드 명명 패턴

```
테스트대상_테스트조건_예상결과

예시:
- signUp_Success
- signUp_DuplicateEmail_Fail
- validateToken_ValidToken_ReturnsTrue
```

### DisplayName 활용

```java
@Test
@DisplayName("이메일 중복 시 회원가입 실패 - 409 Conflict")
void signUp_DuplicateEmail_Fail() {
  // ...
}
```

---

## 🔍 테스트 범위

### ✅ 테스트된 기능

#### 회원가입
- ✅ 정상 회원가입
- ✅ 이메일 중복 검증
- ✅ 이메일 형식 검증
- ✅ 비밀번호 길이 검증
- ✅ 필수 필드 검증
- ✅ 비밀번호 BCrypt 암호화
- ✅ 여러 사용자 동시 가입

#### 로그인
- ✅ 정상 로그인
- ✅ JWT 토큰 발급
- ✅ 잘못된 비밀번호 처리
- ✅ 존재하지 않는 사용자 처리
- ✅ 토큰 형식 검증

#### JWT 처리
- ✅ 토큰 생성
- ✅ 토큰 검증 (유효/무효)
- ✅ 토큰에서 이메일 추출
- ✅ 잘못된 형식 처리
- ✅ null/빈 토큰 처리
- ✅ 토큰 일관성

#### 데이터베이스
- ✅ 사용자 CRUD
- ✅ 이메일 유니크 제약
- ✅ 역할 저장 (USER, ADMIN)
- ✅ 카운트 및 존재 확인

---

## 🎓 테스트 예제 코드

### 회원가입 테스트

```java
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
      .andExpect(content().string("회원가입이 완료되었습니다"));
}
```

### 로그인 테스트

```java
@Test
@DisplayName("로그인 성공 및 JWT 토큰 발급")
void signIn_Success() {
  // Given - 먼저 회원가입
  SignUpRequest signUpRequest = new SignUpRequest(
      "signin@example.com",
      "password123",
      "로그인 테스트"
  );
  authService.signUp(signUpRequest);
  
  // When - 로그인
  SignInRequest signInRequest = new SignInRequest(
      "signin@example.com",
      "password123"
  );
  AuthResponse response = authService.signIn(signInRequest);
  
  // Then
  assertThat(response).isNotNull();
  assertThat(response.getToken()).isNotNull();
  assertThat(response.getToken()).isNotEmpty();
  assertThat(response.getType()).isEqualTo("Bearer");
  assertThat(response.getEmail()).isEqualTo("signin@example.com");
}
```

### JWT 검증 테스트

```java
@Test
@DisplayName("유효한 JWT 토큰 검증 성공")
void validateToken_ValidToken_ReturnsTrue() {
  // Given
  UserDetails userDetails = User.builder()
      .username("valid@example.com")
      .password("password")
      .authorities(Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER")))
      .build();
  
  Authentication authentication = new UsernamePasswordAuthenticationToken(
      userDetails, null, userDetails.getAuthorities()
  );
  
  String token = jwtTokenProvider.generateToken(authentication);
  
  // When
  boolean isValid = jwtTokenProvider.validateToken(token);
  
  // Then
  assertThat(isValid).isTrue();
}
```

---

## 🛠️ 추가 테스트 권장 사항

### 향후 추가할 테스트

#### 1. JWT 필터 테스트
```java
@Test
@DisplayName("JWT 필터 - 인증된 요청 처리")
void jwtFilter_AuthenticatedRequest() {
  // JwtAuthenticationFilter 단위 테스트
}
```

#### 2. 보안 설정 테스트
```java
@Test
@DisplayName("공개 엔드포인트 접근 허용")
void securityConfig_PublicEndpoints() {
  // /signup, /signin 접근 가능 확인
}

@Test
@DisplayName("보호된 엔드포인트 인증 필요")
void securityConfig_ProtectedEndpoints() {
  // 인증 없이 접근 시 401 확인
}
```

#### 3. 성능 테스트
```java
@Test
@DisplayName("동시 회원가입 성능 테스트")
void signUp_ConcurrentUsers() {
  // 다수 사용자 동시 가입 시 성능 측정
}
```

#### 4. 통합 시나리오 테스트
```java
@Test
@DisplayName("전체 시나리오: 회원가입 → 로그인 → 인증된 요청")
void fullScenario_SignUpToAuthenticatedRequest() {
  // 실제 사용자 플로우 시뮬레이션
}
```

---

## 📊 테스트 실행 결과 요약

```bash
$ ./gradlew test

> Task :test

AuthControllerTest > 회원가입 성공 테스트 PASSED
AuthControllerTest > 이메일 중복 시 회원가입 실패 - 409 Conflict PASSED
AuthControllerTest > 이메일 형식 오류 - 400 Bad Request PASSED
AuthControllerTest > 비밀번호 길이 부족 - 400 Bad Request PASSED
AuthControllerTest > 필수 필드 누락 - 400 Bad Request PASSED
AuthControllerTest > 로그인 성공 테스트 PASSED
AuthControllerTest > 잘못된 비밀번호로 로그인 실패 - 401 Unauthorized PASSED
AuthControllerTest > 존재하지 않는 사용자 로그인 실패 - 401 Unauthorized PASSED

AuthServiceTest > 회원가입 성공 PASSED
AuthServiceTest > 이메일 중복 시 회원가입 실패 PASSED
AuthServiceTest > 로그인 성공 및 JWT 토큰 발급 PASSED
AuthServiceTest > 잘못된 비밀번호로 로그인 실패 PASSED
AuthServiceTest > 존재하지 않는 사용자 로그인 실패 PASSED
AuthServiceTest > 비밀번호 암호화 검증 PASSED
AuthServiceTest > 여러 사용자 회원가입 성공 PASSED

JwtTokenProviderTest > JWT 토큰 생성 성공 PASSED
JwtTokenProviderTest > JWT 토큰에서 이메일 추출 성공 PASSED
JwtTokenProviderTest > 유효한 JWT 토큰 검증 성공 PASSED
JwtTokenProviderTest > 잘못된 형식의 JWT 토큰 검증 실패 PASSED
JwtTokenProviderTest > 빈 토큰 검증 실패 PASSED
JwtTokenProviderTest > null 토큰 검증 실패 PASSED
JwtTokenProviderTest > JWT 토큰 일관성 테스트 - 같은 사용자는 다른 토큰 생성 PASSED

UserRepositoryTest > 사용자 저장 및 조회 성공 PASSED
UserRepositoryTest > 이메일로 사용자 조회 - 존재하지 않는 경우 PASSED
UserRepositoryTest > 이메일 존재 여부 확인 - 존재하는 경우 PASSED
UserRepositoryTest > 이메일 존재 여부 확인 - 존재하지 않는 경우 PASSED
UserRepositoryTest > 이메일 유니크 제약 조건 테스트 PASSED
UserRepositoryTest > 여러 사용자 저장 및 카운트 PASSED
UserRepositoryTest > 사용자 삭제 테스트 PASSED
UserRepositoryTest > 관리자 역할 사용자 저장 PASSED

BUILD SUCCESSFUL
```

---

## 🎉 결론

- ✅ **30개 테스트 모두 통과**
- ✅ **모든 계층 테스트 완료** (Controller, Service, Security, Repository)
- ✅ **주요 기능 완전 커버** (회원가입, 로그인, JWT, 데이터베이스)
- ✅ **에러 케이스 검증** (유효성, 중복, 인증 실패)

프로젝트의 핵심 기능이 안정적으로 작동함을 검증했습니다! 🚀

