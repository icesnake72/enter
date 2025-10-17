# Spring Boot 3.5.6 업그레이드 가이드

## 업그레이드 일시
- 날짜: 2025-10-11

## 업그레이드 내역

### 1. Spring Boot 버전 업그레이드
| 항목 | 이전 버전 | 업그레이드 버전 |
|------|----------|---------------|
| Spring Boot | 3.2.1 | 3.5.6 |
| Spring Dependency Management | 1.1.4 | 1.1.7 |
| JJWT (JWT 라이브러리) | 0.11.5 | 0.12.6 |

### 2. 코드 변경 사항

#### JwtTokenProvider.java 수정
JJWT 0.12.6에서 API가 변경되어 다음과 같이 수정했습니다:

**JWT 토큰 생성 (generateToken)**
```java
// 변경 전 (0.11.5)
return Jwts.builder()
    .setSubject(userPrincipal.getUsername())
    .setIssuedAt(new Date())
    .setExpiration(new Date(System.currentTimeMillis() + jwtExpirationMs))
    .signWith(key, SignatureAlgorithm.HS512)
    .compact();

// 변경 후 (0.12.6)
return Jwts.builder()
    .subject(userPrincipal.getUsername())
    .issuedAt(new Date())
    .expiration(new Date(System.currentTimeMillis() + jwtExpirationMs))
    .signWith(key)  // 알고리즘 자동 선택
    .compact();
```

**JWT 토큰 파싱 및 검증**
```java
// 변경 전 (0.11.5)
Jwts.parserBuilder()
    .setSigningKey(key)
    .build()
    .parseClaimsJws(token)
    .getBody()
    .getSubject();

// 변경 후 (0.12.6)
Jwts.parser()
    .verifyWith(key)
    .build()
    .parseSignedClaims(token)
    .getPayload()
    .getSubject();
```

**주요 API 변경사항**
- `parserBuilder()` → `parser()`
- `setSigningKey()` → `verifyWith()`
- `parseClaimsJws()` → `parseSignedClaims()`
- `getBody()` → `getPayload()`
- `setSubject()` → `subject()`
- `setIssuedAt()` → `issuedAt()`
- `setExpiration()` → `expiration()`
- `signWith(key, algorithm)` → `signWith(key)` (알고리즘 자동 선택)

#### Import 문 정리
```java
// 변경 전
import io.jsonwebtoken.*;

// 변경 후 (필요한 클래스만 명시적으로 import)
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.UnsupportedJwtException;
```

### 3. 테스트 결과

✅ **전체 테스트: 9/9 통과 (100%)**

| 테스트 항목 | 상태 | HTTP 코드 |
|------------|------|-----------|
| 신규 회원가입 | ✅ | 200 OK |
| 중복 이메일 검증 | ✅ | 409 Conflict |
| 유효성 검증 (짧은 비밀번호) | ✅ | 400 Bad Request |
| 로그인 및 JWT 발급 | ✅ | 200 OK |
| 잘못된 비밀번호 | ✅ | 401 Unauthorized |
| JWT 인증된 리소스 접근 | ✅ | 200 OK |
| 로그아웃 | ✅ | 200 OK |
| 인증 없는 접근 차단 | ✅ | 401 Unauthorized |
| 잘못된 토큰 차단 | ✅ | 401 Unauthorized |

### 4. 호환성 확인

- ✅ Java 17 호환
- ✅ Gradle 8.5 호환
- ✅ H2 Database 정상 작동
- ✅ Spring Security 정상 작동
- ✅ JWT 토큰 생성 및 검증 정상 작동
- ✅ 모든 API 엔드포인트 정상 작동

### 5. 주의사항

#### Deprecated API 경고
빌드 시 `SecurityConfig.java`에서 deprecated API 사용 경고가 발생합니다:
```
Note: /Users/eunbumkim/Documents/Projects/sdcom/enter/src/main/java/com/sdcom/enter/security/SecurityConfig.java uses or overrides a deprecated API.
```

이는 Spring Security의 일부 설정 메서드가 deprecated 되었기 때문이며, 기능상 문제는 없습니다. 향후 Spring Security의 새로운 설정 방식으로 마이그레이션을 권장합니다.

#### JWT Secret Key
- JWT secret key는 최소 512비트(64바이트) 이상이어야 합니다
- 현재 `application.properties`의 설정이 적절합니다
- 프로덕션 환경에서는 환경 변수로 관리하는 것을 권장합니다

### 6. 업그레이드 후 이점

1. **최신 보안 패치**: Spring Boot 3.5.6의 모든 보안 업데이트 적용
2. **성능 개선**: 최신 버전의 성능 최적화 포함
3. **JWT 라이브러리 개선**: 
   - 더 명확하고 직관적인 API
   - 개선된 보안 기능
   - 더 나은 에러 메시지
4. **미래 호환성**: 최신 버전을 사용하여 향후 업그레이드 부담 감소

### 7. 다음 단계 권장사항

1. **Gradle 버전 업그레이드**
   - 현재: Gradle 8.5
   - 권장: Gradle 8.10 이상
   - Spring Boot 3.5.x는 Gradle 8.10+ 최적화

2. **Deprecated API 해결**
   - `SecurityConfig.java`의 deprecated 메서드를 새로운 API로 마이그레이션

3. **테스트 코드 추가**
   - JUnit 단위 테스트 작성
   - 통합 테스트 추가

## 롤백 방법

만약 문제가 발생할 경우 다음과 같이 롤백할 수 있습니다:

```gradle
// build.gradle
plugins {
  id 'java'
  id 'org.springframework.boot' version '3.2.1'
  id 'io.spring.dependency-management' version '1.1.4'
}

dependencies {
  // JWT
  implementation 'io.jsonwebtoken:jjwt-api:0.11.5'
  runtimeOnly 'io.jsonwebtoken:jjwt-impl:0.11.5'
  runtimeOnly 'io.jsonwebtoken:jjwt-jackson:0.11.5'
}
```

그리고 `JwtTokenProvider.java`의 코드를 이전 버전으로 되돌려야 합니다.

## 결론

✅ **업그레이드 성공**

Spring Boot 3.5.6 및 JJWT 0.12.6으로의 업그레이드가 성공적으로 완료되었으며, 모든 기능이 정상적으로 작동합니다. 기존 API와의 호환성도 유지되고 있습니다.

