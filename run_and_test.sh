#!/bin/bash

echo "======================================"
echo "Enter 프로젝트 빌드 및 테스트 자동화"
echo "======================================"
echo

# 색상 정의
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# 1. 기존 프로세스 종료
echo "1. 기존 프로세스 종료 중..."
pkill -f "gradle.*bootRun" 2>/dev/null
sleep 2
echo -e "${GREEN}✅ 기존 프로세스 종료 완료${NC}"
echo

# 2. 프로젝트 빌드
echo "2. 프로젝트 빌드 중..."
./gradlew clean build -x test
if [ $? -ne 0 ]; then
  echo -e "${RED}❌ 빌드 실패${NC}"
  exit 1
fi
echo -e "${GREEN}✅ 빌드 완료${NC}"
echo

# 3. 애플리케이션 실행
echo "3. 애플리케이션 실행 중..."
./gradlew bootRun > /tmp/spring-boot-app.log 2>&1 &
APP_PID=$!
echo "애플리케이션 PID: $APP_PID"
echo -e "${GREEN}✅ 애플리케이션 백그라운드 실행 시작${NC}"
echo

# 4. 서버 시작 대기
echo "4. 서버 시작 대기 중 (최대 30초)..."
COUNTER=0
MAX_WAIT=30
while [ $COUNTER -lt $MAX_WAIT ]; do
  # 8080 포트가 열렸는지 확인
  if lsof -Pi :8080 -sTCP:LISTEN -t >/dev/null 2>&1 ; then
    echo -e "${GREEN}✅ 서버가 시작되었습니다 (${COUNTER}초 소요)${NC}"
    break
  fi
  
  # 프로세스가 종료되었는지 확인
  if ! kill -0 $APP_PID 2>/dev/null; then
    echo -e "${RED}❌ 애플리케이션이 시작 중에 종료되었습니다${NC}"
    echo "로그 확인:"
    tail -20 /tmp/spring-boot-app.log
    exit 1
  fi
  
  echo -n "."
  sleep 1
  COUNTER=$((COUNTER+1))
done

if [ $COUNTER -eq $MAX_WAIT ]; then
  echo -e "${RED}❌ 서버 시작 타임아웃 (30초)${NC}"
  kill $APP_PID 2>/dev/null
  exit 1
fi
echo

# 5. API 테스트 실행
echo "5. API 테스트 실행 중..."
echo "======================================"
bash test_api_full.sh
TEST_RESULT=$?
echo "======================================"
echo

# 6. 서비스 정지
echo "6. 서비스 정지 중..."
kill $APP_PID 2>/dev/null
sleep 2

# 혹시 종료되지 않았으면 강제 종료
if kill -0 $APP_PID 2>/dev/null; then
  echo -e "${YELLOW}⚠️  프로세스가 응답하지 않아 강제 종료합니다${NC}"
  kill -9 $APP_PID 2>/dev/null
fi

# Gradle 프로세스도 정리
pkill -f "gradle.*bootRun" 2>/dev/null

echo -e "${GREEN}✅ 서비스 정지 완료${NC}"
echo

# 7. 최종 결과
echo "======================================"
if [ $TEST_RESULT -eq 0 ]; then
  echo -e "${GREEN}✅ 모든 작업이 성공적으로 완료되었습니다!${NC}"
else
  echo -e "${RED}❌ 테스트 실패${NC}"
fi
echo "======================================"
echo

echo "로그 파일 위치: /tmp/spring-boot-app.log"
echo "로그 확인: tail -f /tmp/spring-boot-app.log"

exit $TEST_RESULT

