# Enter 프로젝트 시스템 흐름도

## 📚 목차
1. [회원가입 흐름](#1-회원가입-흐름)
2. [로그인 및 JWT 발급 흐름](#2-로그인-및-jwt-발급-흐름)
3. [JWT 인증 흐름](#3-jwt-인증-흐름)
4. [전체 시스템 아키텍처](#4-전체-시스템-아키텍처)
5. [상세 흐름 - 로그인 프로세스](#5-상세-흐름---로그인-프로세스)
6. [상세 흐름 - JWT 인증 프로세스](#6-상세-흐름---jwt-인증-프로세스)
7. [보안 계층 상세](#7-보안-계층-상세)
8. [JWT 토큰 구조](#8-jwt-토큰-구조)
9. [데이터베이스 구조](#9-데이터베이스-구조)
10. [에러 처리 흐름](#10-에러-처리-흐름)
11. [API 호출 흐름 전체 보기](#11-api-호출-흐름-전체-보기)
12. [보안 흐름 요약](#12-보안-흐름-요약)
13. [사용 예시](#13-사용-예시)
14. [주요 클래스 역할](#14-주요-클래스-역할)
15. [보안 체크리스트](#15-보안-체크리스트)
16. [클래스 다이어그램](#16-클래스-다이어그램-class-diagram)
17. [클래스 의존성 다이어그램](#17-클래스-의존성-다이어그램)

---

## 1. 회원가입 흐름

### 시퀀스 다이어그램

```mermaid
sequenceDiagram
    actor User as 사용자
    participant Controller as AuthController
    participant Service as AuthService
    participant Repo as UserRepository
    participant DB as H2 Database
    participant Encoder as BCryptPasswordEncoder
    
    User->>Controller: POST /api/auth/signup<br/>{email, password, name}
    
    Note over Controller: @Valid 검증<br/>(이메일 형식, 비밀번호 길이)
    
    Controller->>Service: signUp(request)
    
    Service->>Repo: existsByEmail(email)
    Repo->>DB: SELECT * FROM users WHERE email=?
    DB-->>Repo: 결과 반환
    Repo-->>Service: true/false
    
    alt 이메일 중복
        Service-->>Controller: DuplicateEmailException
        Controller-->>User: 409 Conflict<br/>이미 사용 중인 이메일
    else 이메일 사용 가능
        Service->>Encoder: encode(password)
        Encoder-->>Service: 암호화된 비밀번호
        
        Service->>Repo: save(user)
        Repo->>DB: INSERT INTO users VALUES(...)
        DB-->>Repo: 저장 완료
        Repo-->>Service: User 객체
        
        Service-->>Controller: void (성공)
        Controller-->>User: 200 OK<br/>회원가입 완료
    end
```

### 플로우차트

```mermaid
flowchart TD
    Start([사용자 회원가입 요청]) --> Validate{유효성 검증}
    
    Validate -->|실패| Error400[400 Bad Request<br/>유효성 검증 실패]
    Validate -->|성공| CheckEmail{이메일<br/>중복 체크}
    
    CheckEmail -->|중복| Error409[409 Conflict<br/>이메일 중복]
    CheckEmail -->|사용 가능| EncryptPw[비밀번호 암호화<br/>BCrypt]
    
    EncryptPw --> CreateUser[User 엔티티 생성<br/>Role=ROLE_USER]
    CreateUser --> SaveDB[(DB 저장)]
    SaveDB --> Success200[200 OK<br/>회원가입 완료]
    
    Error400 --> End([종료])
    Error409 --> End
    Success200 --> End
    
    style Start fill:#e1f5ff
    style Success200 fill:#d4edda
    style Error400 fill:#f8d7da
    style Error409 fill:#fff3cd
    style SaveDB fill:#e2e3e5
```

---

## 2. 로그인 및 JWT 발급 흐름

### 시퀀스 다이어그램

```mermaid
sequenceDiagram
    actor User as 사용자
    participant Controller as AuthController
    participant Service as AuthService
    participant AuthMgr as AuthenticationManager
    participant Provider as DaoAuthenticationProvider
    participant UserDetails as CustomUserDetailsService
    participant Repo as UserRepository
    participant DB as H2 Database
    participant Encoder as BCryptPasswordEncoder
    participant JwtProvider as JwtTokenProvider
    
    User->>Controller: POST /api/auth/signin<br/>{email, password}
    
    Controller->>Service: signIn(request)
    
    Service->>AuthMgr: authenticate(UsernamePasswordAuthenticationToken)
    
    AuthMgr->>Provider: authenticate(token)
    
    Provider->>UserDetails: loadUserByUsername(email)
    UserDetails->>Repo: findByEmail(email)
    Repo->>DB: SELECT * FROM users WHERE email=?
    DB-->>Repo: User 데이터
    Repo-->>UserDetails: Optional<User>
    
    alt 사용자 없음
        UserDetails-->>Provider: UsernameNotFoundException
        Provider-->>Service: BadCredentialsException
        Service-->>Controller: AuthenticationException
        Controller-->>User: 401 Unauthorized<br/>인증 실패
    else 사용자 존재
        UserDetails-->>Provider: UserDetails 객체
        
        Provider->>Encoder: matches(입력 password, DB password)
        Encoder-->>Provider: true/false
        
        alt 비밀번호 불일치
            Provider-->>Service: BadCredentialsException
            Service-->>Controller: AuthenticationException
            Controller-->>User: 401 Unauthorized<br/>비밀번호 오류
        else 비밀번호 일치
            Provider-->>AuthMgr: Authentication 객체
            AuthMgr-->>Service: Authentication 객체
            
            Service->>JwtProvider: generateToken(authentication)
            
            Note over JwtProvider: JWT 토큰 생성<br/>- subject: email<br/>- issuedAt: 현재시간<br/>- expiration: 24시간 후<br/>- signWith: HS512
            
            JwtProvider-->>Service: JWT 토큰 문자열
            
            Service->>Repo: findByEmail(email)
            Repo->>DB: SELECT * FROM users WHERE email=?
            DB-->>Repo: User 데이터
            Repo-->>Service: User 객체
            
            Service->>Service: AuthResponse 생성<br/>(token, email, name)
            
            Service-->>Controller: AuthResponse
            Controller-->>User: 200 OK<br/>{token, type, email, name}
        end
    end
```

### 플로우차트

```mermaid
flowchart TD
    Start([로그인 요청<br/>email, password]) --> Validate{유효성 검증}
    
    Validate -->|실패| Error400[400 Bad Request]
    Validate -->|성공| FindUser{사용자 조회<br/>DB}
    
    FindUser -->|없음| Error401A[401 Unauthorized<br/>사용자 없음]
    FindUser -->|존재| CheckPw{비밀번호<br/>검증}
    
    CheckPw -->|불일치| Error401B[401 Unauthorized<br/>비밀번호 오류]
    CheckPw -->|일치| CreateAuth[Authentication<br/>객체 생성]
    
    CreateAuth --> GenerateJWT[JWT 토큰 생성]
    
    Note1[["JWT 토큰 내용:<br/>• subject: 사용자 email<br/>• issuedAt: 발급 시간<br/>• expiration: 만료 시간<br/>• signature: HS512 서명"]]
    
    GenerateJWT -.-> Note1
    GenerateJWT --> BuildResponse[AuthResponse 생성<br/>token + 사용자 정보]
    
    BuildResponse --> Success200[200 OK<br/>JWT 토큰 반환]
    
    Error400 --> End([종료])
    Error401A --> End
    Error401B --> End
    Success200 --> End
    
    style Start fill:#e1f5ff
    style Success200 fill:#d4edda
    style Error400 fill:#f8d7da
    style Error401A fill:#f8d7da
    style Error401B fill:#f8d7da
    style Note1 fill:#fff3cd
    style GenerateJWT fill:#cfe2ff
```

---

## 3. JWT 인증 흐름

### 시퀀스 다이어그램

```mermaid
sequenceDiagram
    actor User as 사용자
    participant Filter as JwtAuthenticationFilter
    participant JwtProvider as JwtTokenProvider
    participant UserDetails as CustomUserDetailsService
    participant Repo as UserRepository
    participant DB as H2 Database
    participant Security as SecurityContextHolder
    participant Controller as AuthController
    
    User->>Filter: GET /api/auth/test<br/>Header: Authorization: Bearer {token}
    
    Note over Filter: shouldNotFilter() 체크<br/>/signup, /signin은 건너뜀
    
    Filter->>Filter: getJwtFromRequest()<br/>Bearer 토큰 추출
    
    alt 토큰 없음
        Filter->>Controller: 다음 필터로 진행
        Controller-->>User: 401 Unauthorized<br/>(SecurityConfig 규칙)
    else 토큰 있음
        Filter->>JwtProvider: validateToken(jwt)
        
        alt 토큰 유효하지 않음<br/>(만료, 잘못된 형식 등)
            JwtProvider-->>Filter: false
            Filter->>Controller: 인증 정보 없이 진행
            Controller-->>User: 401 Unauthorized
        else 토큰 유효
            JwtProvider-->>Filter: true
            
            Filter->>JwtProvider: getUserEmailFromToken(jwt)
            JwtProvider-->>Filter: 사용자 email
            
            Filter->>UserDetails: loadUserByUsername(email)
            UserDetails->>Repo: findByEmail(email)
            Repo->>DB: SELECT * FROM users WHERE email=?
            DB-->>Repo: User 데이터
            Repo-->>UserDetails: Optional<User>
            UserDetails-->>Filter: UserDetails 객체
            
            Filter->>Filter: UsernamePasswordAuthenticationToken 생성
            Filter->>Security: setAuthentication(authentication)
            
            Note over Security: SecurityContext에<br/>인증 정보 저장
            
            Filter->>Controller: 인증 완료, 다음 필터로 진행
            Controller->>Controller: 비즈니스 로직 처리
            Controller-->>User: 200 OK<br/>요청 처리 결과
        end
    end
```

### 플로우차트

```mermaid
flowchart TD
    Start([보호된 리소스 요청<br/>+ JWT 토큰]) --> CheckPath{경로 체크<br/>shouldNotFilter}
    
    CheckPath -->|/signup, /signin| SkipFilter[필터 건너뜀<br/>다음 필터로]
    CheckPath -->|기타 경로| ExtractToken[Authorization 헤더에서<br/>Bearer 토큰 추출]
    
    ExtractToken --> HasToken{토큰 존재?}
    
    HasToken -->|없음| NoAuth[인증 정보 없이<br/>다음 필터로]
    HasToken -->|있음| ValidateToken{토큰 유효성<br/>검증}
    
    ValidateToken -->|유효하지 않음<br/>만료/잘못된 형식| LogError[에러 로깅<br/>인증 정보 없이 진행]
    ValidateToken -->|유효| ExtractEmail[토큰에서<br/>email 추출]
    
    ExtractEmail --> LoadUser[UserDetails<br/>조회]
    LoadUser --> CreateAuth[Authentication<br/>객체 생성]
    CreateAuth --> SetContext[SecurityContext에<br/>인증 정보 저장]
    
    SetContext --> AuthSuccess[인증 완료<br/>다음 필터로]
    
    SkipFilter --> Controller{SecurityConfig<br/>권한 체크}
    NoAuth --> Controller
    LogError --> Controller
    AuthSuccess --> Controller
    
    Controller -->|인증 필요 & 인증 없음| Error401[401 Unauthorized]
    Controller -->|인증 완료 또는<br/>공개 엔드포인트| ProcessRequest[요청 처리]
    
    ProcessRequest --> Success200[200 OK<br/>응답 반환]
    
    Error401 --> End([종료])
    Success200 --> End
    
    style Start fill:#e1f5ff
    style Success200 fill:#d4edda
    style Error401 fill:#f8d7da
    style SetContext fill:#cfe2ff
    style ValidateToken fill:#fff3cd
```

---

## 4. 전체 시스템 아키텍처

### 컴포넌트 다이어그램

```mermaid
graph TB
    subgraph Client["클라이언트"]
        Browser[웹 브라우저/앱]
    end
    
    subgraph SecurityLayer["보안 계층"]
        SecurityConfig[SecurityConfig<br/>보안 설정]
        JwtFilter[JwtAuthenticationFilter<br/>JWT 필터]
        JwtProvider[JwtTokenProvider<br/>토큰 생성/검증]
        UserDetailsService[CustomUserDetailsService<br/>사용자 인증 정보]
    end
    
    subgraph Controller["컨트롤러 계층"]
        AuthController[AuthController<br/>인증 API]
    end
    
    subgraph Service["서비스 계층"]
        AuthService[AuthService<br/>인증 비즈니스 로직]
    end
    
    subgraph Repository["저장소 계층"]
        UserRepo[UserRepository<br/>JPA Repository]
    end
    
    subgraph Exception["예외 처리"]
        GlobalHandler[GlobalExceptionHandler<br/>전역 예외 처리]
    end
    
    subgraph Database["데이터베이스"]
        H2[(H2 Database<br/>In-Memory)]
    end
    
    Browser -->|HTTP 요청| SecurityConfig
    SecurityConfig -->|필터 체인| JwtFilter
    JwtFilter -->|JWT 검증| JwtProvider
    JwtFilter -->|사용자 로드| UserDetailsService
    UserDetailsService -->|조회| UserRepo
    
    JwtFilter -->|인증 완료| AuthController
    AuthController -->|비즈니스 로직| AuthService
    AuthService -->|토큰 생성| JwtProvider
    AuthService -->|사용자 조회/저장| UserRepo
    
    UserRepo -->|SQL 쿼리| H2
    
    AuthController -.->|예외 발생| GlobalHandler
    AuthService -.->|예외 발생| GlobalHandler
    GlobalHandler -.->|에러 응답| Browser
    
    AuthController -->|정상 응답| Browser
    
    style Browser fill:#e1f5ff
    style SecurityConfig fill:#fff3cd
    style JwtFilter fill:#fff3cd
    style JwtProvider fill:#cfe2ff
    style AuthController fill:#d4edda
    style AuthService fill:#d4edda
    style UserRepo fill:#e2e3e5
    style H2 fill:#f8f9fa
    style GlobalHandler fill:#f8d7da
```

---

## 5. 상세 흐름 - 로그인 프로세스

### 단계별 상세 설명

```mermaid
flowchart TD
    Start([POST /api/auth/signin]) --> Step1[1단계: 요청 수신<br/>AuthController]
    
    Step1 --> Step2[2단계: 유효성 검증<br/>@Valid SignInRequest]
    
    Step2 --> Step3[3단계: AuthService 호출<br/>signIn method]
    
    Step3 --> Step4[4단계: AuthenticationManager<br/>인증 처리]
    
    Step4 --> Step5[5단계: DaoAuthenticationProvider<br/>사용자 확인]
    
    Step5 --> Step6[6단계: CustomUserDetailsService<br/>사용자 정보 로드]
    
    Step6 --> Step7[7단계: UserRepository<br/>DB 조회]
    
    Step7 --> Step8{사용자 존재?}
    
    Step8 -->|없음| Error1[UsernameNotFoundException<br/>→ 401 Unauthorized]
    Step8 -->|있음| Step9[8단계: BCrypt 비밀번호 검증]
    
    Step9 --> Step10{비밀번호 일치?}
    
    Step10 -->|불일치| Error2[BadCredentialsException<br/>→ 401 Unauthorized]
    Step10 -->|일치| Step11[9단계: Authentication 객체 생성]
    
    Step11 --> Step12[10단계: JwtTokenProvider<br/>JWT 토큰 생성]
    
    Step12 --> Step13["11단계: JWT 토큰 구성<br/>• Header: alg=HS512<br/>• Payload: sub=email, iat, exp<br/>• Signature: HMAC-SHA512"]
    
    Step13 --> Step14[12단계: 사용자 정보 재조회<br/>UserRepository]
    
    Step14 --> Step15[13단계: AuthResponse 생성<br/>token + email + name]
    
    Step15 --> Step16[14단계: 200 OK 응답<br/>JWT 토큰 반환]
    
    Error1 --> End([종료])
    Error2 --> End
    Step16 --> End
    
    style Start fill:#e1f5ff
    style Step12 fill:#cfe2ff
    style Step13 fill:#cfe2ff
    style Step16 fill:#d4edda
    style Error1 fill:#f8d7da
    style Error2 fill:#f8d7da
```

---

## 6. 상세 흐름 - JWT 인증 프로세스

### 단계별 상세 설명

```mermaid
flowchart TD
    Start([GET /api/auth/test<br/>+ JWT Token]) --> Step1[1단계: JwtAuthenticationFilter<br/>요청 가로챔]
    
    Step1 --> Step2{shouldNotFilter?<br/>공개 엔드포인트?}
    
    Step2 -->|Yes: /signup, /signin| Skip[필터 건너뜀<br/>다음 필터로]
    Step2 -->|No: 보호된 엔드포인트| Step3[2단계: Authorization 헤더<br/>토큰 추출]
    
    Step3 --> Step4{토큰 형식<br/>Bearer {token}?}
    
    Step4 -->|아니오| NoToken[토큰 없음<br/>인증 정보 없이 진행]
    Step4 -->|예| Step5[3단계: Bearer 제거<br/>순수 JWT 추출]
    
    Step5 --> Step6[4단계: JwtTokenProvider<br/>validateToken 호출]
    
    Step6 --> Step7{토큰 검증}
    
    Step7 -->|만료| LogExpired[ERROR 로그:<br/>만료된 토큰]
    Step7 -->|잘못된 형식| LogMalformed[ERROR 로그:<br/>잘못된 형식]
    Step7 -->|유효하지 않음| LogInvalid[ERROR 로그:<br/>기타 오류]
    
    LogExpired --> NoAuth[인증 실패<br/>다음 필터로]
    LogMalformed --> NoAuth
    LogInvalid --> NoAuth
    
    Step7 -->|유효| Step8[5단계: getUserEmailFromToken<br/>email 추출]
    
    Step8 --> Step9[6단계: CustomUserDetailsService<br/>loadUserByUsername]
    
    Step9 --> Step10[7단계: UserRepository<br/>findByEmail]
    
    Step10 --> Step11[8단계: UserDetails 객체 생성<br/>권한 포함]
    
    Step11 --> Step12[9단계: UsernamePasswordAuthenticationToken<br/>인증 객체 생성]
    
    Step12 --> Step13[10단계: WebAuthenticationDetailsSource<br/>요청 상세 정보 추가]
    
    Step13 --> Step14[11단계: SecurityContextHolder<br/>인증 정보 저장]
    
    Step14 --> Step15[12단계: 다음 필터로 진행<br/>filterChain.doFilter]
    
    Skip --> SecurityCheck{SecurityConfig<br/>권한 체크}
    NoToken --> SecurityCheck
    NoAuth --> SecurityCheck
    Step15 --> SecurityCheck
    
    SecurityCheck -->|인증 필요 & 인증 없음| Error401[401 Unauthorized]
    SecurityCheck -->|인증 완료| Controller[13단계: Controller<br/>비즈니스 로직 처리]
    
    Controller --> Success[14단계: 200 OK<br/>응답 반환]
    
    Error401 --> End([종료])
    Success --> End
    
    style Start fill:#e1f5ff
    style Step6 fill:#cfe2ff
    style Step8 fill:#cfe2ff
    style Step14 fill:#fff3cd
    style Success fill:#d4edda
    style Error401 fill:#f8d7da
    style LogExpired fill:#f8d7da
    style LogMalformed fill:#f8d7da
    style LogInvalid fill:#f8d7da
```

---

## 7. 보안 계층 상세

### Spring Security Filter Chain

```mermaid
flowchart LR
    Request([HTTP 요청]) --> F1[DisableEncodeUrlFilter]
    F1 --> F2[WebAsyncManagerIntegrationFilter]
    F2 --> F3[SecurityContextHolderFilter]
    F3 --> F4[HeaderWriterFilter]
    F4 --> F5[LogoutFilter]
    F5 --> F6[JwtAuthenticationFilter<br/>★ 커스텀 필터]
    F6 --> F7[RequestCacheAwareFilter]
    F7 --> F8[SecurityContextHolderAwareRequestFilter]
    F8 --> F9[AnonymousAuthenticationFilter]
    F9 --> F10[SessionManagementFilter]
    F10 --> F11[ExceptionTranslationFilter]
    F11 --> F12[AuthorizationFilter]
    F12 --> Controller([Controller 도달])
    
    style F6 fill:#cfe2ff,stroke:#0066cc,stroke-width:3px
    style Request fill:#e1f5ff
    style Controller fill:#d4edda
```

---

## 8. JWT 토큰 구조

### JWT 토큰 분석

```mermaid
graph TD
    JWT[JWT 토큰<br/>eyJhbGciOiJIUzUxMiJ9.eyJzdWI...] --> Parts[3개 파트<br/>점으로 구분]
    
    Parts --> Header[Header<br/>Base64 인코딩]
    Parts --> Payload[Payload<br/>Base64 인코딩]
    Parts --> Signature[Signature<br/>암호화된 서명]
    
    Header --> HeaderContent["<b>헤더 내용</b><br/>{<br/>  'alg': 'HS512',<br/>  'typ': 'JWT'<br/>}"]
    
    Payload --> PayloadContent["<b>페이로드 내용</b><br/>{<br/>  'sub': 'user@example.com',<br/>  'iat': 1760113608,<br/>  'exp': 1760200008<br/>}"]
    
    Signature --> SigContent["<b>서명 생성</b><br/>HMACSHA512(<br/>  base64(header) + '.' +<br/>  base64(payload),<br/>  secret_key<br/>)"]
    
    style JWT fill:#e1f5ff
    style Header fill:#fff3cd
    style Payload fill:#d4edda
    style Signature fill:#f8d7da
    style HeaderContent fill:#fff9e6
    style PayloadContent fill:#e8f5e9
    style SigContent fill:#ffebee
```

### JWT 생성 및 검증 알고리즘

```mermaid
flowchart TD
    subgraph Generate["JWT 생성 (로그인 시)"]
        G1[사용자 인증 성공] --> G2[Payload 생성<br/>subject, iat, exp]
        G2 --> G3[Header 생성<br/>alg: HS512]
        G3 --> G4[Secret Key로 서명<br/>HMAC-SHA512]
        G4 --> G5[Base64 인코딩]
        G5 --> G6[최종 JWT 토큰]
    end
    
    subgraph Verify["JWT 검증 (API 요청 시)"]
        V1[JWT 토큰 수신] --> V2[토큰 파싱<br/>Header, Payload, Signature]
        V2 --> V3{서명 검증<br/>Secret Key로}
        V3 -->|실패| V4[MalformedJwtException<br/>인증 실패]
        V3 -->|성공| V5{만료 시간 체크<br/>exp vs 현재 시간}
        V5 -->|만료| V6[ExpiredJwtException<br/>인증 실패]
        V5 -->|유효| V7[Payload에서<br/>사용자 정보 추출]
        V7 --> V8[인증 성공]
    end
    
    G6 -.->|클라이언트 저장| V1
    
    style G6 fill:#d4edda
    style V8 fill:#d4edda
    style V4 fill:#f8d7da
    style V6 fill:#f8d7da
```

---

## 9. 데이터베이스 구조

### ERD (Entity Relationship Diagram)

```mermaid
erDiagram
    USERS {
        bigint id PK "자동 증가"
        varchar email UK "이메일 (고유)"
        varchar password "암호화된 비밀번호"
        varchar name "사용자 이름"
        varchar role "역할 (ROLE_USER, ROLE_ADMIN)"
    }
```

---

## 10. 에러 처리 흐름

### 예외 처리 시퀀스

```mermaid
sequenceDiagram
    participant Controller as Controller
    participant Service as Service/Component
    participant Handler as GlobalExceptionHandler
    participant Client as 클라이언트
    
    alt 이메일 중복 (회원가입)
        Service->>Handler: DuplicateEmailException
        Handler->>Handler: handleDuplicateEmailException
        Handler->>Client: 409 Conflict<br/>ErrorResponse
    else 사용자 없음
        Service->>Handler: UserNotFoundException
        Handler->>Handler: handleUserNotFoundException
        Handler->>Client: 404 Not Found<br/>ErrorResponse
    else 인증 실패
        Service->>Handler: BadCredentialsException
        Handler->>Handler: handleAuthenticationException
        Handler->>Client: 401 Unauthorized<br/>ErrorResponse
    else 유효성 검증 실패
        Controller->>Handler: MethodArgumentNotValidException
        Handler->>Handler: handleValidationException
        Handler->>Client: 400 Bad Request<br/>필드별 에러
    else 일반 예외
        Service->>Handler: Exception
        Handler->>Handler: handleGlobalException
        Handler->>Client: 500 Internal Server Error<br/>ErrorResponse
    end
```

---

## 11. API 호출 흐름 전체 보기

### 회원가입 → 로그인 → 인증된 요청

```mermaid
sequenceDiagram
    actor User as 사용자
    participant API as REST API
    participant Auth as 인증 시스템
    participant DB as 데이터베이스
    
    rect rgb(230, 245, 255)
    Note over User,DB: 1️⃣ 회원가입
    User->>API: POST /api/auth/signup<br/>{email, password, name}
    API->>DB: 이메일 중복 체크
    DB-->>API: 사용 가능
    API->>DB: 사용자 저장 (비밀번호 암호화)
    DB-->>API: 저장 완료
    API-->>User: 200 OK
    end
    
    rect rgb(255, 245, 230)
    Note over User,DB: 2️⃣ 로그인
    User->>API: POST /api/auth/signin<br/>{email, password}
    API->>Auth: 인증 요청
    Auth->>DB: 사용자 조회
    DB-->>Auth: 사용자 정보
    Auth->>Auth: 비밀번호 검증 (BCrypt)
    Auth->>Auth: JWT 토큰 생성
    Auth-->>API: JWT 토큰
    API-->>User: 200 OK<br/>{token, email, name}
    User->>User: 토큰 저장 (localStorage 등)
    end
    
    rect rgb(230, 255, 230)
    Note over User,DB: 3️⃣ 인증된 요청
    User->>API: GET /api/auth/test<br/>Authorization: Bearer {token}
    API->>Auth: JWT 토큰 검증
    Auth->>Auth: 토큰 파싱 및 검증
    Auth->>DB: 토큰의 사용자 정보 확인
    DB-->>Auth: 사용자 정보
    Auth-->>API: 인증 성공
    API->>API: 비즈니스 로직 처리
    API-->>User: 200 OK<br/>요청 결과
    end
    
    rect rgb(255, 230, 230)
    Note over User,DB: 4️⃣ 로그아웃
    User->>API: POST /api/auth/signout<br/>Authorization: Bearer {token}
    API-->>User: 200 OK
    User->>User: 토큰 삭제
    Note over User: 클라이언트에서 토큰 삭제<br/>(JWT는 Stateless)
    end
```

---

## 12. 보안 흐름 요약

```mermaid
mindmap
  root((JWT 인증 시스템))
    회원가입
      유효성 검증
        이메일 형식
        비밀번호 길이 8자+
        필수 필드 체크
      이메일 중복 체크
      비밀번호 암호화
        BCrypt 알고리즘
        Salt 자동 생성
      DB 저장
    로그인
      사용자 인증
        이메일로 사용자 조회
        비밀번호 BCrypt 검증
      JWT 토큰 생성
        HS512 알고리즘
        24시간 만료
        Secret Key 서명
      토큰 반환
    JWT 인증
      토큰 추출
        Authorization Header
        Bearer 스킴
      토큰 검증
        서명 검증
        만료 시간 체크
        형식 검증
      사용자 정보 로드
        토큰에서 email 추출
        DB에서 사용자 조회
        UserDetails 생성
      SecurityContext 설정
    예외 처리
      409 Conflict
        이메일 중복
      401 Unauthorized
        인증 실패
        토큰 만료/무효
      400 Bad Request
        유효성 검증 실패
      404 Not Found
        사용자 없음
```

---

## 13. 사용 예시

### 실제 API 호출 시나리오

```mermaid
sequenceDiagram
    actor User as 사용자
    participant App as 애플리케이션
    
    Note over User,App: 시나리오: 신규 사용자 가입 후 보호된 리소스 접근
    
    User->>App: 1. 회원가입 요청
    App-->>User: ✅ 회원가입 완료
    
    User->>App: 2. 로그인 요청
    App-->>User: ✅ JWT 토큰 발급
    Note over User: 토큰 저장:<br/>eyJhbGciOiJIUzUxMiJ9...
    
    User->>App: 3. 보호된 리소스 요청<br/>(토큰 포함)
    App-->>User: ✅ 데이터 반환
    
    User->>App: 4. 또 다른 요청<br/>(같은 토큰 재사용)
    App-->>User: ✅ 데이터 반환
    
    Note over User,App: 24시간 후...
    
    User->>App: 5. 요청 (만료된 토큰)
    App-->>User: ❌ 401 Unauthorized<br/>토큰 만료
    
    User->>App: 6. 재로그인
    App-->>User: ✅ 새 JWT 토큰 발급
```

---

## 14. 주요 클래스 역할

| 클래스 | 역할 | 주요 메서드 |
|--------|------|------------|
| **AuthController** | REST API 엔드포인트 제공 | `signUp()`, `signIn()`, `signOut()`, `test()` |
| **AuthService** | 인증 비즈니스 로직 처리 | `signUp()`, `signIn()` |
| **JwtAuthenticationFilter** | JWT 토큰 검증 필터 | `doFilterInternal()`, `shouldNotFilter()` |
| **JwtTokenProvider** | JWT 토큰 생성 및 검증 | `generateToken()`, `validateToken()`, `getUserEmailFromToken()` |
| **CustomUserDetailsService** | 사용자 정보 로드 | `loadUserByUsername()` |
| **SecurityConfig** | Spring Security 설정 | `filterChain()`, `authenticationManager()` |
| **GlobalExceptionHandler** | 전역 예외 처리 | 각종 `@ExceptionHandler` 메서드 |
| **UserRepository** | 사용자 데이터 접근 | `findByEmail()`, `existsByEmail()` |

---

## 15. 보안 체크리스트

```mermaid
flowchart TD
    Start([API 요청]) --> Check1{공개<br/>엔드포인트?}
    
    Check1 -->|Yes: /signup, /signin| Allow[즉시 허용<br/>JWT 검증 불필요]
    Check1 -->|No: 보호된 엔드포인트| Check2{JWT 토큰<br/>존재?}
    
    Check2 -->|없음| Deny1[❌ 401 Unauthorized]
    Check2 -->|있음| Check3{토큰<br/>형식 유효?}
    
    Check3 -->|Bearer 스킴 아님| Deny2[❌ 401 Unauthorized]
    Check3 -->|유효| Check4{서명<br/>검증?}
    
    Check4 -->|실패| Deny3[❌ 401 Unauthorized<br/>잘못된 토큰]
    Check4 -->|성공| Check5{만료<br/>확인?}
    
    Check5 -->|만료됨| Deny4[❌ 401 Unauthorized<br/>토큰 만료]
    Check5 -->|유효| Check6{사용자<br/>존재?}
    
    Check6 -->|없음| Deny5[❌ 401 Unauthorized<br/>사용자 없음]
    Check6 -->|존재| Success[✅ 인증 성공<br/>요청 처리]
    
    Allow --> Process[요청 처리]
    Success --> Process
    Process --> Response[응답 반환]
    
    Deny1 --> End([종료])
    Deny2 --> End
    Deny3 --> End
    Deny4 --> End
    Deny5 --> End
    Response --> End
    
    style Start fill:#e1f5ff
    style Success fill:#d4edda
    style Allow fill:#d4edda
    style Deny1 fill:#f8d7da
    style Deny2 fill:#f8d7da
    style Deny3 fill:#f8d7da
    style Deny4 fill:#f8d7da
    style Deny5 fill:#f8d7da
    style Response fill:#d4edda
```

---

## 16. 클래스 다이어그램 (Class Diagram)

### 전체 클래스 구조

```mermaid
classDiagram
    %% Entity Layer
    class User {
        -Long id
        -String email
        -String password
        -String name
        -Role role
        +getId()
        +getEmail()
        +getPassword()
        +getName()
        +getRole()
    }
    
    class Role {
        <<enumeration>>
        ROLE_USER
        ROLE_ADMIN
    }
    
    %% Repository Layer
    class UserRepository {
        <<interface>>
        +findByEmail(String email) Optional~User~
        +existsByEmail(String email) boolean
        +save(User user) User
        +findById(Long id) Optional~User~
    }
    
    class JpaRepository {
        <<interface>>
    }
    
    %% DTO Layer
    class SignUpRequest {
        -String email
        -String password
        -String name
        +getEmail()
        +getPassword()
        +getName()
    }
    
    class SignInRequest {
        -String email
        -String password
        +getEmail()
        +getPassword()
    }
    
    class AuthResponse {
        -String token
        -String type
        -String email
        -String name
        +getToken()
        +getType()
        +getEmail()
        +getName()
    }
    
    class ErrorResponse {
        -LocalDateTime timestamp
        -int status
        -String error
        -String message
        -String path
        +getTimestamp()
        +getStatus()
        +getError()
        +getMessage()
        +getPath()
    }
    
    %% Service Layer
    class AuthService {
        -UserRepository userRepository
        -PasswordEncoder passwordEncoder
        -AuthenticationManager authenticationManager
        -JwtTokenProvider tokenProvider
        +signUp(SignUpRequest request) void
        +signIn(SignInRequest request) AuthResponse
    }
    
    %% Controller Layer
    class AuthController {
        -AuthService authService
        +signUp(SignUpRequest request) ResponseEntity
        +signIn(SignInRequest request) ResponseEntity~AuthResponse~
        +signOut() ResponseEntity
        +test() ResponseEntity
    }
    
    %% Security Layer
    class SecurityConfig {
        -CustomUserDetailsService userDetailsService
        -JwtAuthenticationFilter jwtAuthenticationFilter
        +passwordEncoder() PasswordEncoder
        +authenticationProvider() DaoAuthenticationProvider
        +authenticationManager(AuthenticationConfiguration) AuthenticationManager
        +filterChain(HttpSecurity) SecurityFilterChain
    }
    
    class JwtTokenProvider {
        -String jwtSecret
        -long jwtExpirationMs
        +generateToken(Authentication) String
        +getUserEmailFromToken(String token) String
        +validateToken(String token) boolean
    }
    
    class JwtAuthenticationFilter {
        -JwtTokenProvider tokenProvider
        -UserDetailsService userDetailsService
        +shouldNotFilter(HttpServletRequest) boolean
        +doFilterInternal(HttpServletRequest, HttpServletResponse, FilterChain) void
        -getJwtFromRequest(HttpServletRequest) String
    }
    
    class CustomUserDetailsService {
        -UserRepository userRepository
        +loadUserByUsername(String email) UserDetails
    }
    
    class OncePerRequestFilter {
        <<abstract>>
    }
    
    class UserDetailsService {
        <<interface>>
    }
    
    %% Exception Layer
    class DuplicateEmailException {
        +DuplicateEmailException(String message)
    }
    
    class UserNotFoundException {
        +UserNotFoundException(String message)
    }
    
    class GlobalExceptionHandler {
        +handleDuplicateEmailException(DuplicateEmailException, HttpServletRequest) ResponseEntity~ErrorResponse~
        +handleUserNotFoundException(UserNotFoundException, HttpServletRequest) ResponseEntity~ErrorResponse~
        +handleAuthenticationException(Exception, HttpServletRequest) ResponseEntity~ErrorResponse~
        +handleValidationException(MethodArgumentNotValidException, HttpServletRequest) ResponseEntity~Map~
        +handleGlobalException(Exception, HttpServletRequest) ResponseEntity~ErrorResponse~
    }
    
    class RuntimeException {
        <<Java>>
    }
    
    %% Relationships - Entity
    User --> Role : contains
    
    %% Relationships - Repository
    UserRepository --|> JpaRepository : extends
    UserRepository ..> User : manages
    
    %% Relationships - Controller
    AuthController --> AuthService : uses
    AuthController ..> SignUpRequest : receives
    AuthController ..> SignInRequest : receives
    AuthController ..> AuthResponse : returns
    
    %% Relationships - Service
    AuthService --> UserRepository : uses
    AuthService --> JwtTokenProvider : uses
    AuthService ..> SignUpRequest : processes
    AuthService ..> SignInRequest : processes
    AuthService ..> AuthResponse : creates
    AuthService ..> User : manages
    
    %% Relationships - Security
    SecurityConfig --> CustomUserDetailsService : uses
    SecurityConfig --> JwtAuthenticationFilter : uses
    CustomUserDetailsService ..|> UserDetailsService : implements
    CustomUserDetailsService --> UserRepository : uses
    JwtAuthenticationFilter --|> OncePerRequestFilter : extends
    JwtAuthenticationFilter --> JwtTokenProvider : uses
    JwtAuthenticationFilter --> UserDetailsService : uses
    
    %% Relationships - Exception
    DuplicateEmailException --|> RuntimeException : extends
    UserNotFoundException --|> RuntimeException : extends
    GlobalExceptionHandler ..> ErrorResponse : creates
    GlobalExceptionHandler ..> DuplicateEmailException : handles
    GlobalExceptionHandler ..> UserNotFoundException : handles
    
    %% Service throws exceptions
    AuthService ..> DuplicateEmailException : throws
    AuthService ..> UserNotFoundException : throws
```

### 레이어별 클래스 구조

```mermaid
graph TB
    subgraph Controller["🎮 Controller Layer"]
        AuthController[AuthController]
    end
    
    subgraph Service["⚙️ Service Layer"]
        AuthService[AuthService]
    end
    
    subgraph Repository["💾 Repository Layer"]
        UserRepository[UserRepository]
    end
    
    subgraph Entity["📦 Entity Layer"]
        User[User]
        Role[Role enum]
    end
    
    subgraph DTO["📄 DTO Layer"]
        SignUpRequest[SignUpRequest]
        SignInRequest[SignInRequest]
        AuthResponse[AuthResponse]
        ErrorResponse[ErrorResponse]
    end
    
    subgraph Security["🔒 Security Layer"]
        SecurityConfig[SecurityConfig]
        JwtTokenProvider[JwtTokenProvider]
        JwtAuthenticationFilter[JwtAuthenticationFilter]
        CustomUserDetailsService[CustomUserDetailsService]
    end
    
    subgraph Exception["⚠️ Exception Layer"]
        GlobalExceptionHandler[GlobalExceptionHandler]
        DuplicateEmailException[DuplicateEmailException]
        UserNotFoundException[UserNotFoundException]
    end
    
    AuthController --> AuthService
    AuthService --> UserRepository
    AuthService --> JwtTokenProvider
    UserRepository --> User
    User --> Role
    
    SecurityConfig --> CustomUserDetailsService
    SecurityConfig --> JwtAuthenticationFilter
    CustomUserDetailsService --> UserRepository
    JwtAuthenticationFilter --> JwtTokenProvider
    JwtAuthenticationFilter --> CustomUserDetailsService
    
    AuthController -.-> SignUpRequest
    AuthController -.-> SignInRequest
    AuthController -.-> AuthResponse
    
    AuthService -.-> DuplicateEmailException
    AuthService -.-> UserNotFoundException
    
    GlobalExceptionHandler -.-> ErrorResponse
    GlobalExceptionHandler -.-> DuplicateEmailException
    GlobalExceptionHandler -.-> UserNotFoundException
    
    style Controller fill:#e1f5ff
    style Service fill:#d4edda
    style Repository fill:#fff3cd
    style Entity fill:#f8d7da
    style DTO fill:#e2e3e5
    style Security fill:#cfe2ff
    style Exception fill:#f8d7da
```

### 주요 클래스 상세 설명

#### 1. Entity Layer

| 클래스 | 설명 | 주요 필드 |
|--------|------|-----------|
| **User** | 사용자 엔티티 | `id`, `email`, `password`, `name`, `role` |
| **Role** | 사용자 역할 Enum | `ROLE_USER`, `ROLE_ADMIN` |

#### 2. Repository Layer

| 클래스 | 설명 | 주요 메서드 |
|--------|------|------------|
| **UserRepository** | JPA 사용자 레포지토리 | `findByEmail()`, `existsByEmail()`, `save()` |

#### 3. Service Layer

| 클래스 | 설명 | 주요 메서드 |
|--------|------|------------|
| **AuthService** | 인증 비즈니스 로직 | `signUp()`, `signIn()` |

#### 4. Controller Layer

| 클래스 | 설명 | 주요 메서드 |
|--------|------|------------|
| **AuthController** | REST API 엔드포인트 | `signUp()`, `signIn()`, `signOut()`, `test()` |

#### 5. DTO Layer

| 클래스 | 설명 | 사용 목적 |
|--------|------|-----------|
| **SignUpRequest** | 회원가입 요청 DTO | 이메일, 비밀번호, 이름 전달 |
| **SignInRequest** | 로그인 요청 DTO | 이메일, 비밀번호 전달 |
| **AuthResponse** | 인증 응답 DTO | JWT 토큰 및 사용자 정보 반환 |
| **ErrorResponse** | 에러 응답 DTO | 에러 정보 통일된 형식으로 반환 |

#### 6. Security Layer

| 클래스 | 설명 | 주요 역할 |
|--------|------|-----------|
| **SecurityConfig** | Spring Security 설정 | 필터 체인, 인증 관리자 설정 |
| **JwtTokenProvider** | JWT 토큰 관리 | 토큰 생성, 검증, 파싱 |
| **JwtAuthenticationFilter** | JWT 인증 필터 | 요청에서 토큰 추출 및 검증 |
| **CustomUserDetailsService** | 사용자 정보 로드 | DB에서 사용자 정보 조회 |

#### 7. Exception Layer

| 클래스 | 설명 | HTTP 상태 |
|--------|------|-----------|
| **DuplicateEmailException** | 이메일 중복 예외 | 409 Conflict |
| **UserNotFoundException** | 사용자 미발견 예외 | 404 Not Found |
| **GlobalExceptionHandler** | 전역 예외 처리 | 다양한 HTTP 상태 코드 반환 |

---

## 17. 클래스 의존성 다이어그램

### 의존성 흐름

```mermaid
flowchart TD
    Client([클라이언트 요청])
    
    Client --> AuthController
    
    AuthController --> |"사용"|AuthService
    AuthController --> |"전달"|SignUpRequest
    AuthController --> |"전달"|SignInRequest
    AuthController --> |"반환"|AuthResponse
    
    AuthService --> |"사용"|UserRepository
    AuthService --> |"사용"|JwtTokenProvider
    AuthService --> |"사용"|PasswordEncoder["PasswordEncoder<br/>(BCrypt)"]
    AuthService --> |"사용"|AuthenticationManager
    AuthService --> |"발생"|DuplicateEmailException
    AuthService --> |"발생"|UserNotFoundException
    
    UserRepository --> |"관리"|User
    User --> |"포함"|Role
    
    JwtAuthenticationFilter --> |"사용"|JwtTokenProvider
    JwtAuthenticationFilter --> |"사용"|CustomUserDetailsService
    
    CustomUserDetailsService --> |"사용"|UserRepository
    CustomUserDetailsService --> |"구현"|UserDetailsService
    
    SecurityConfig --> |"설정"|CustomUserDetailsService
    SecurityConfig --> |"설정"|JwtAuthenticationFilter
    SecurityConfig --> |"생성"|PasswordEncoder
    
    GlobalExceptionHandler --> |"처리"|DuplicateEmailException
    GlobalExceptionHandler --> |"처리"|UserNotFoundException
    GlobalExceptionHandler --> |"처리"|BadCredentialsException["BadCredentialsException"]
    GlobalExceptionHandler --> |"생성"|ErrorResponse
    
    style Client fill:#e1f5ff
    style AuthController fill:#d4edda
    style AuthService fill:#d4edda
    style UserRepository fill:#fff3cd
    style User fill:#f8d7da
    style SecurityConfig fill:#cfe2ff
    style JwtTokenProvider fill:#cfe2ff
    style JwtAuthenticationFilter fill:#cfe2ff
    style GlobalExceptionHandler fill:#f8d7da
```

### 패키지 구조

```mermaid
graph TB
    subgraph com.sdcom.enter
        subgraph controller
            AC[AuthController]
        end
        
        subgraph service
            AS[AuthService]
        end
        
        subgraph repository
            UR[UserRepository]
        end
        
        subgraph entity
            U[User]
            R[Role]
        end
        
        subgraph dto
            SUReq[SignUpRequest]
            SIReq[SignInRequest]
            AResp[AuthResponse]
            EResp[ErrorResponse]
        end
        
        subgraph security
            SC[SecurityConfig]
            JTP[JwtTokenProvider]
            JAF[JwtAuthenticationFilter]
            CUDS[CustomUserDetailsService]
        end
        
        subgraph exception
            GEH[GlobalExceptionHandler]
            DEE[DuplicateEmailException]
            UNFE[UserNotFoundException]
        end
    end
    
    AC --> AS
    AS --> UR
    AS --> JTP
    UR --> U
    U --> R
    
    SC --> CUDS
    SC --> JAF
    JAF --> JTP
    JAF --> CUDS
    CUDS --> UR
    
    AS -.-> DEE
    AS -.-> UNFE
    GEH -.-> EResp
    
    style controller fill:#e1f5ff
    style service fill:#d4edda
    style repository fill:#fff3cd
    style entity fill:#f8d7da
    style dto fill:#e2e3e5
    style security fill:#cfe2ff
    style exception fill:#f8d7da
```

---

## 요약

이 문서는 Enter 프로젝트의 전체 인증 및 JWT 시스템의 흐름을 상세하게 설명합니다:

- **회원가입**: 유효성 검증 → 중복 체크 → 비밀번호 암호화 → DB 저장
- **로그인**: 사용자 인증 → 비밀번호 검증 → JWT 토큰 생성 → 토큰 반환
- **JWT 인증**: 토큰 추출 → 서명 검증 → 만료 확인 → 사용자 정보 로드 → 인증 완료
- **예외 처리**: 각 단계에서 발생할 수 있는 예외를 GlobalExceptionHandler에서 일관되게 처리
- **클래스 구조**: 7개 레이어로 구성된 명확한 아키텍처 (Controller, Service, Repository, Entity, DTO, Security, Exception)

모든 다이어그램은 Mermaid 문법으로 작성되어 GitHub, GitLab 등에서 자동으로 렌더링됩니다.

