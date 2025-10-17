# Enter - Spring Boot 인증 API 프로젝트

Spring Security와 JWT를 이용한 회원가입, 로그인, 로그아웃 API

## 기술 스택

- Java 17
- Spring Boot 3.5.6
- Spring Security
- Spring Data JPA
- JWT 0.12.6 (JSON Web Token)
- H2 Database
- Gradle 8.5
- Lombok

## 프로젝트 구조

```
enter/
├── src/
│   ├── main/
│   │   ├── java/com/sdcom/enter/
│   │   │   ├── controller/      # REST API 컨트롤러
│   │   │   ├── service/          # 비즈니스 로직
│   │   │   ├── security/         # Spring Security 설정
│   │   │   ├── entity/           # JPA 엔티티
│   │   │   ├── repository/       # 데이터 접근 계층
│   │   │   ├── dto/              # 데이터 전송 객체
│   │   │   └── EnterApplication.java
│   │   └── resources/
│   │       └── application.properties
│   └── test/
├── build.gradle
└── settings.gradle
```

## 실행 방법

### 1. 수동 실행

#### 빌드
```bash
./gradlew clean build -x test
```

#### 실행
```bash
./gradlew bootRun
```

#### 정지
```bash
# 기본 종료
pkill -f "gradle.*bootRun"

# 강제 종료 (응답 없을 때)
pkill -9 -f "gradle.*bootRun"

# 포트 기반 종료
lsof -ti:8080 | xargs kill -9
```

서버가 `http://localhost:8080`에서 실행됩니다.

### 2. 자동화 스크립트 실행

#### ⭐ 수동 테스트용 서버 시작 (권장)
```bash
bash start_server.sh
```
**기능:**
- 기존 프로세스 자동 정지
- 프로젝트 빌드
- 서버 백그라운드 실행
- 서버 시작 대기 및 확인
- 수동 테스트를 위해 서버 실행 상태 유지

**사용 후 정지:**
```bash
bash stop_service.sh
```

#### 전체 자동 테스트 (빌드 + 실행 + 테스트 + 정지)
```bash
bash run_and_test.sh
```
- 전체 워크플로우 자동화
- 테스트 완료 후 자동 정지
- CI/CD에 적합

#### 빠른 자동 테스트
```bash
bash quick_test.sh
```
간단한 버전의 자동 테스트 스크립트

#### 서비스 정지
```bash
bash stop_service.sh
```
실행 중인 모든 관련 프로세스 안전하게 정리

### 3. H2 콘솔 접속

브라우저에서 `http://localhost:8080/h2-console` 접속
- JDBC URL: `jdbc:h2:mem:testdb`
- Username: `sa`
- Password: (비어있음)

## API 엔드포인트

### 회원가입
```http
POST /api/auth/signup
Content-Type: application/json

{
  "email": "user@example.com",
  "password": "password123",
  "name": "홍길동"
}
```

### 로그인
```http
POST /api/auth/signin
Content-Type: application/json

{
  "email": "user@example.com",
  "password": "password123"
}
```

**응답 예시:**
```json
{
  "token": "eyJhbGciOiJIUzUxMiJ9...",
  "type": "Bearer",
  "email": "user@example.com",
  "name": "홍길동"
}
```

### 로그아웃
```http
POST /api/auth/signout
Authorization: Bearer {token}
```

### 보호된 엔드포인트 테스트
```http
GET /api/auth/test
Authorization: Bearer {token}
```

## 테스트

### 자동 테스트 스크립트 실행

프로젝트에는 두 가지 테스트 스크립트가 포함되어 있습니다:

#### 1. 기본 테스트 (test_api.sh)
```bash
bash test_api.sh
```

#### 2. 전체 테스트 (test_api_full.sh)
모든 시나리오를 포함한 종합 테스트:
```bash
bash test_api_full.sh
```

**테스트 항목**:
- ✅ 회원가입 (신규 사용자)
- ✅ 중복 이메일 검증 (409 Conflict)
- ✅ 유효성 검증 (400 Bad Request)
- ✅ 로그인 및 JWT 토큰 발급
- ✅ 잘못된 비밀번호 (401 Unauthorized)
- ✅ 인증된 리소스 접근
- ✅ 로그아웃
- ✅ 인증 없는 접근 차단
- ✅ 잘못된 토큰 차단

### 수동 테스트 (cURL)

#### 회원가입
```bash
curl -X POST http://localhost:8080/api/auth/signup \
  -H "Content-Type: application/json" \
  -d '{"email":"test@example.com","password":"password123","name":"테스트"}'
```

#### 로그인
```bash
curl -X POST http://localhost:8080/api/auth/signin \
  -H "Content-Type: application/json" \
  -d '{"email":"test@example.com","password":"password123"}'
```

#### 보호된 리소스 접근
```bash
curl -X GET http://localhost:8080/api/auth/test \
  -H "Authorization: Bearer {여기에_토큰_입력}"
```

## 주요 기능

### 인증 및 보안
- ✅ JWT 기반 인증
- ✅ 비밀번호 암호화 (BCrypt)
- ✅ 이메일 중복 검사
- ✅ 입력 값 검증 (Validation)
- ✅ Stateless 세션 관리
- ✅ Spring Security 통합

### 예외 처리
- ✅ 전역 예외 처리 (GlobalExceptionHandler)
- ✅ 커스텀 예외 클래스
- ✅ 상세한 에러 응답 (ErrorResponse)
- ✅ HTTP 상태 코드 적절한 반환

### 데이터베이스
- ✅ H2 인메모리 데이터베이스
- ✅ JPA/Hibernate ORM
- ✅ 자동 테이블 생성

### 로깅
- ✅ SLF4J 로거 통합
- ✅ 주요 이벤트 로깅 (회원가입, 로그인 등)
- ✅ 예외 발생 시 상세 로깅

## 보안 설정

- CSRF 비활성화 (REST API용)
- Stateless 세션 정책
- JWT 토큰 유효기간: 24시간
- 비밀번호 최소 길이: 8자

## 개발 환경 설정

application.properties에서 다음 설정을 수정할 수 있습니다:

```properties
# JWT 설정
jwt.secret=your-secret-key
jwt.expiration=86400000

# 서버 포트
server.port=8080
```

## 에러 응답 형식

모든 에러는 다음과 같은 일관된 형식으로 반환됩니다:

```json
{
  "timestamp": "2025-10-11T01:18:39.646865",
  "status": 409,
  "error": "Conflict",
  "message": "이미 사용 중인 이메일입니다",
  "path": "/api/auth/signup"
}
```

### HTTP 상태 코드

| 코드 | 설명 | 예시 |
|------|------|------|
| 200 | 성공 | 정상 요청 처리 |
| 400 | 잘못된 요청 | 유효성 검증 실패 |
| 401 | 인증 실패 | 잘못된 비밀번호, 유효하지 않은 토큰 |
| 404 | 찾을 수 없음 | 존재하지 않는 사용자 |
| 409 | 충돌 | 이메일 중복 |
| 500 | 서버 오류 | 내부 서버 오류 |

## 추가 문서

- **[빠른 시작 가이드](QUICK_START.md)** ⭐ - 3단계로 시작하기 (초보자용)
- **[테스트 가이드](TEST_GUIDE.md)** - JUnit 테스트 코드 및 실행 방법 (30개 테스트)
- [시스템 흐름도](src/main/resources/doc/SYSTEM_FLOWCHART.md) - 로그인, JWT 발급, 인증 프로세스 다이어그램
- [서비스 관리 가이드](SERVICE_MANAGEMENT.md) - 빌드, 실행, 정지 방법 상세 가이드
- [테스트 보고서](TEST_REPORT.md) - 전체 테스트 결과 및 개선 사항
- [Spring Boot 3.5.6 업그레이드](UPGRADE_3.5.6.md) - 업그레이드 내역
- [설치 완료](SETUP_COMPLETE.md) - 초기 설정 가이드

## 라이센스

MIT License

