# 빠른 시작 가이드

## 🚀 3단계로 시작하기

### 1단계: 서버 시작

```bash
bash start_server.sh
```

**실행 결과:**
```
======================================
Enter 프로젝트 서버 시작
======================================

[1/3] 기존 프로세스 정지 중...
✅ 기존 프로세스 정지 완료

[2/3] 프로젝트 빌드 중...
✅ 빌드 완료

[3/3] 애플리케이션 실행 중...
✅ 서버가 시작되었습니다! (5초 소요)

======================================
✅ 서버 실행 완료!
======================================

📍 서버 정보:
   • URL: http://localhost:8080
   • Process ID: 547
```

---

### 2단계: API 테스트

#### 방법 A: 자동 테스트 스크립트

```bash
bash test_api_full.sh
```

#### 방법 B: curl로 수동 테스트

**회원가입:**
```bash
curl -X POST http://localhost:8080/api/auth/signup \
  -H 'Content-Type: application/json' \
  -d '{"email":"mytest@example.com","password":"password123","name":"홍길동"}'
```

**로그인:**
```bash
curl -X POST http://localhost:8080/api/auth/signin \
  -H 'Content-Type: application/json' \
  -d '{"email":"mytest@example.com","password":"password123"}'
```

**응답 예시:**
```json
{
  "token": "eyJhbGciOiJIUzUxMiJ9...",
  "type": "Bearer",
  "email": "mytest@example.com",
  "name": "홍길동"
}
```

**보호된 리소스 접근:**
```bash
# 위에서 받은 토큰을 사용
curl -X GET http://localhost:8080/api/auth/test \
  -H 'Authorization: Bearer eyJhbGciOiJIUzUxMiJ9...'
```

#### 방법 C: Postman 사용

1. Postman 실행
2. **회원가입**
   - Method: `POST`
   - URL: `http://localhost:8080/api/auth/signup`
   - Headers: `Content-Type: application/json`
   - Body (raw JSON):
     ```json
     {
       "email": "test@example.com",
       "password": "password123",
       "name": "테스트"
     }
     ```

3. **로그인**
   - Method: `POST`
   - URL: `http://localhost:8080/api/auth/signin`
   - Headers: `Content-Type: application/json`
   - Body (raw JSON):
     ```json
     {
       "email": "test@example.com",
       "password": "password123"
     }
     ```
   - 응답에서 `token` 복사

4. **인증된 요청**
   - Method: `GET`
   - URL: `http://localhost:8080/api/auth/test`
   - Headers: 
     - `Authorization: Bearer {위에서_복사한_토큰}`

---

### 3단계: 서버 정지

```bash
bash stop_service.sh
```

**실행 결과:**
```
======================================
Enter 프로젝트 서비스 정지
======================================

1. Gradle bootRun 프로세스 확인 중...
발견된 프로세스: 547
프로세스 종료 중...
✅ Gradle bootRun 프로세스 종료 완료

======================================
✅ 모든 서비스 정지 완료
======================================
```

---

## 🎯 전체 워크플로우

### 수동 테스트 워크플로우

```bash
# 1. 서버 시작
bash start_server.sh

# 2. 테스트 (Postman, curl 등 사용)
# ... 수동으로 API 테스트 ...

# 3. 로그 확인 (필요시)
tail -f /tmp/enter-server.log

# 4. 서버 정지
bash stop_service.sh
```

### 자동 테스트 워크플로우

```bash
# 한 줄로 전체 테스트 완료
bash run_and_test.sh
```

또는

```bash
bash quick_test.sh
```

---

## 💡 유용한 팁

### 서버 상태 확인

```bash
# 실행 중인지 확인
lsof -i:8080

# 프로세스 ID 확인
cat /tmp/enter-server.pid

# 로그 실시간 보기
tail -f /tmp/enter-server.log
```

### 빠른 재시작

```bash
# 정지 후 즉시 시작
bash stop_service.sh && bash start_server.sh
```

### 특정 포트 사용 중일 때

```bash
# 8080 포트를 다른 앱이 사용 중이라면
# application.properties에서 포트 변경:
# server.port=8081

# 또는 강제 종료
lsof -ti:8080 | xargs kill -9
bash start_server.sh
```

---

## 📋 체크리스트

### 개발 시작 전
- [ ] Java 17 설치 확인: `java -version`
- [ ] Gradle 설치 확인: `./gradlew --version`
- [ ] 8080 포트 사용 가능 확인: `lsof -i:8080`

### 테스트 전
- [ ] 최신 코드로 빌드: `bash start_server.sh`
- [ ] 서버 정상 시작 확인: `http://localhost:8080`
- [ ] H2 콘솔 접근 가능 확인: `http://localhost:8080/h2-console`

### 작업 완료 후
- [ ] 서버 정지: `bash stop_service.sh`
- [ ] 프로세스 종료 확인: `lsof -i:8080`
- [ ] 로그 파일 확인 (필요시): `cat /tmp/enter-server.log`

---

## 🆘 문제 해결

### "Port 8080 already in use" 에러

```bash
bash stop_service.sh
bash start_server.sh
```

### 서버가 시작되지 않음

```bash
# 로그 확인
cat /tmp/enter-server.log

# 빌드 문제일 수 있음
./gradlew clean build
```

### 테스트 실패

```bash
# 서버가 실행 중인지 확인
lsof -i:8080

# 로그 확인
tail -50 /tmp/enter-server.log
```

---

## 📚 더 자세한 정보

- [SERVICE_MANAGEMENT.md](SERVICE_MANAGEMENT.md) - 전체 서비스 관리 가이드
- [README.md](README.md) - 프로젝트 전체 문서
- [TEST_REPORT.md](TEST_REPORT.md) - 테스트 보고서

---

## 🎓 학습 순서 추천

1. **시작하기** (현재 문서)
   - `bash start_server.sh`로 서버 시작
   - Postman으로 API 테스트

2. **자동 테스트 실행**
   - `bash run_and_test.sh` 실행
   - 테스트 결과 확인

3. **코드 이해하기**
   - [SYSTEM_FLOWCHART.md](SYSTEM_FLOWCHART.md) - 시스템 흐름도
   - 소스 코드 분석

4. **기능 확장하기**
   - [TEST_REPORT.md](TEST_REPORT.md)의 개선 사항 참고
   - 새로운 기능 추가

즐거운 개발 되세요! 🚀

