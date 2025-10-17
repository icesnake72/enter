# 서비스 관리 가이드

## 📚 목차
1. [빌드, 실행, 테스트](#빌드-실행-테스트)
2. [서비스 정지 방법](#서비스-정지-방법)
3. [자동화 스크립트](#자동화-스크립트)
4. [문제 해결](#문제-해결)

---

## 빌드, 실행, 테스트

### 수동 실행 방법

#### 1단계: 빌드
```bash
./gradlew clean build -x test
```

#### 2단계: 실행
```bash
./gradlew bootRun
```

#### 3단계: 테스트 (다른 터미널에서)
```bash
sleep 15 && bash test_api_full.sh
```

#### 4단계: 정지
```bash
pkill -f "gradle.*bootRun"
```

---

## 서비스 정지 방법

### 방법 1: pkill 사용 (권장) ⭐

```bash
# 기본 종료
pkill -f "gradle.*bootRun"

# 강제 종료 (응답 없을 때)
pkill -9 -f "gradle.*bootRun"
```

**설명:**
- `-f`: 전체 커맨드 라인에서 패턴 검색
- `gradle.*bootRun`: Gradle bootRun 프로세스 매칭
- `-9`: SIGKILL 신호 (강제 종료)

### 방법 2: 포트 기반 종료

```bash
# 8080 포트 사용 프로세스 확인
lsof -ti:8080

# 8080 포트 프로세스 종료
lsof -ti:8080 | xargs kill -9
```

**주의:** 다른 애플리케이션도 8080 포트를 사용할 수 있습니다.

### 방법 3: PID로 종료

```bash
# 프로세스 확인
ps aux | grep "gradle.*bootRun" | grep -v grep

# PID 확인 후 종료
kill [PID]

# 또는 강제 종료
kill -9 [PID]
```

### 방법 4: 전용 스크립트 사용 (가장 안전) ⭐⭐⭐

```bash
bash stop_service.sh
```

**기능:**
- Gradle bootRun 프로세스 자동 검색 및 종료
- 8080 포트의 Java 프로세스만 선별 종료
- Enter 애플리케이션 프로세스 정리
- 다단계 검증으로 안전한 종료

---

## 자동화 스크립트

### 1. 전체 워크플로우 (`run_and_test.sh`) ⭐⭐⭐

**빌드 + 실행 + 테스트 + 정지를 한 번에!**

```bash
bash run_and_test.sh
```

**특징:**
- ✅ 기존 프로세스 자동 정리
- ✅ 빌드 실패 시 자동 중단
- ✅ 서버 시작 대기 (최대 30초, 스마트 감지)
- ✅ 전체 API 테스트 자동 실행
- ✅ 테스트 완료 후 자동 정지
- ✅ 색상으로 구분된 상태 표시
- ✅ 로그 파일 자동 생성 (`/tmp/spring-boot-app.log`)

**실행 과정:**
```
1. 기존 프로세스 종료
2. 프로젝트 빌드
3. 애플리케이션 실행
4. 서버 시작 대기 (포트 체크)
5. API 테스트 실행
6. 서비스 정지
7. 최종 결과 표시
```

### 2. 빠른 테스트 (`quick_test.sh`) ⭐⭐

**간단하고 빠른 테스트**

```bash
bash quick_test.sh
```

**특징:**
- 최소한의 출력
- 빠른 실행
- 테스트 성공/실패만 표시

### 3. 서비스 정지 (`stop_service.sh`) ⭐

**안전하게 모든 관련 프로세스 정리**

```bash
bash stop_service.sh
```

**체크 항목:**
- Gradle bootRun 프로세스
- 8080 포트의 Java 프로세스
- EnterApplication Java 프로세스

---

## 문제 해결

### 문제 1: 서비스가 종료되지 않음

**증상:**
```bash
$ pkill -f "gradle.*bootRun"
# 아무 반응 없음
```

**해결:**
```bash
# 1. 프로세스 확인
ps aux | grep gradle

# 2. 강제 종료
pkill -9 -f "gradle"

# 3. 포트 기반 종료
lsof -ti:8080 | xargs kill -9

# 4. 전용 스크립트 사용
bash stop_service.sh
```

### 문제 2: "Address already in use" 에러

**증상:**
```
Port 8080 was already in use
```

**해결:**
```bash
# 8080 포트 사용 프로세스 확인
lsof -i:8080

# 종료
lsof -ti:8080 | xargs kill -9

# 또는 스크립트 사용
bash stop_service.sh
```

### 문제 3: 여러 프로세스가 실행 중

**증상:**
여러 번 `./gradlew bootRun`을 실행하여 중복 프로세스 발생

**해결:**
```bash
# 모든 Gradle 프로세스 종료
pkill -9 -f gradle

# 8080 포트 정리
lsof -ti:8080 | xargs kill -9

# 또는
bash stop_service.sh
```

### 문제 4: 백그라운드 프로세스 로그 확인

**로그 파일 위치:**
```bash
# run_and_test.sh 실행 시
tail -f /tmp/spring-boot-app.log

# 또는 실시간 로그
./gradlew bootRun --console=plain 2>&1 | tee /tmp/app.log
```

---

## 프로세스 상태 확인 명령어

### 실행 중인 Spring Boot 확인
```bash
# Gradle 프로세스
ps aux | grep "gradle.*bootRun"

# Java 프로세스
ps aux | grep "com.sdcom.enter.EnterApplication"

# 8080 포트
lsof -i:8080

# PID만 출력
pgrep -f "gradle.*bootRun"
```

### 포트 사용 확인
```bash
# 8080 포트 확인
lsof -i:8080

# 리스닝 중인 포트만
lsof -i:8080 -sTCP:LISTEN

# PID만
lsof -ti:8080
```

---

## 권장 워크플로우

### 개발 중 (자주 테스트)
```bash
# 빠른 테스트
bash quick_test.sh
```

### 전체 검증 (배포 전)
```bash
# 상세한 테스트
bash run_and_test.sh
```

### 서비스만 실행
```bash
# 실행
./gradlew bootRun

# 정지 (다른 터미널에서)
bash stop_service.sh
```

### 개발 서버로 계속 실행
```bash
# 백그라운드 실행 + 로그 저장
nohup ./gradlew bootRun > app.log 2>&1 &

# PID 저장
echo $! > app.pid

# 나중에 정지
kill $(cat app.pid)
```

---

## 단축 명령어 (별칭 설정)

`.zshrc` 또는 `.bashrc`에 추가하면 편리합니다:

```bash
# Enter 프로젝트 별칭
alias enter-build='cd ~/Documents/Projects/sdcom/enter && ./gradlew clean build -x test'
alias enter-run='cd ~/Documents/Projects/sdcom/enter && ./gradlew bootRun'
alias enter-stop='pkill -f "gradle.*bootRun"'
alias enter-test='cd ~/Documents/Projects/sdcom/enter && bash test_api_full.sh'
alias enter-quick='cd ~/Documents/Projects/sdcom/enter && bash quick_test.sh'
alias enter-full='cd ~/Documents/Projects/sdcom/enter && bash run_and_test.sh'
```

**사용 예시:**
```bash
enter-build   # 빌드
enter-run     # 실행
enter-test    # 테스트
enter-stop    # 정지
enter-quick   # 빠른 테스트 (빌드+실행+테스트+정지)
```

---

## 스크립트 파일 목록

| 파일 | 용도 | 실행 시간 | 권장도 |
|------|------|----------|--------|
| `start_server.sh` | **수동 테스트용 서버 시작** | ~10초 | ⭐⭐⭐ |
| `stop_service.sh` | 서비스 정지 전용 | ~2초 | ⭐⭐⭐ |
| `run_and_test.sh` | 전체 워크플로우 (자동 테스트) | ~30초 | ⭐⭐ |
| `quick_test.sh` | 빠른 자동 테스트 | ~20초 | ⭐⭐ |
| `test_api.sh` | 기본 API 테스트 | ~5초 | ⭐ |
| `test_api_full.sh` | 전체 API 테스트 (9개 시나리오) | ~5초 | ⭐⭐ |

---

## 스크립트 사용 가이드

### ⭐ 수동 테스트하기 (권장)

#### 1. 서버 시작
```bash
bash start_server.sh
```
서버가 백그라운드에서 실행되며, Postman이나 curl로 수동 테스트 가능합니다.

#### 2. 수동으로 API 테스트
```bash
# 회원가입
curl -X POST http://localhost:8080/api/auth/signup \
  -H 'Content-Type: application/json' \
  -d '{"email":"test@example.com","password":"password123","name":"테스트"}'

# 로그인
curl -X POST http://localhost:8080/api/auth/signin \
  -H 'Content-Type: application/json' \
  -d '{"email":"test@example.com","password":"password123"}'
```

#### 3. 서버 정지
```bash
bash stop_service.sh
```

### ⭐⭐ 자동 테스트하기

```bash
# 전체 자동 테스트 (빌드 + 실행 + 테스트 + 정지)
bash run_and_test.sh

# 또는 빠른 버전
bash quick_test.sh
```

## 요약

### ✅ 가장 간단한 방법

**수동 테스트용 (권장):**
```bash
# 서버 시작
bash start_server.sh

# 테스트 후 정지
bash stop_service.sh
```

**자동 테스트:**
```bash
bash run_and_test.sh
```

**서비스 정지만:**
```bash
bash stop_service.sh
```

**또는:**
```bash
pkill -f "gradle.*bootRun"
```

### 🔍 현재 상태 확인

```bash
# 실행 중인지 확인
pgrep -f "gradle.*bootRun" && echo "실행 중" || echo "정지됨"

# 포트 확인
lsof -i:8080
```

### 💡 팁

1. **Ctrl+C로 종료 안 될 때**: `pkill -9 -f "gradle"`
2. **포트가 사용 중일 때**: `lsof -ti:8080 | xargs kill -9`
3. **확실한 정리**: `bash stop_service.sh`
4. **로그 확인**: `tail -f /tmp/spring-boot-app.log` (run_and_test.sh 사용 시)

