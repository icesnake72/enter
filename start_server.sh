#!/bin/bash

echo "======================================"
echo "Enter 프로젝트 서버 시작"
echo "======================================"
echo

# 색상 정의
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# 1. 기존 프로세스 정지
echo -e "${BLUE}[1/3] 기존 프로세스 정지 중...${NC}"
pkill -f "gradle.*bootRun" 2>/dev/null
sleep 2

# 8080 포트 확인
if lsof -Pi :8080 -sTCP:LISTEN -t >/dev/null 2>&1 ; then
  echo -e "${YELLOW}⚠️  8080 포트가 사용 중입니다. 정리 중...${NC}"
  lsof -ti:8080 -sTCP:LISTEN | while read pid; do
    if ps -p $pid | grep -q java; then
      kill -9 $pid 2>/dev/null
    fi
  done
  sleep 2
fi

echo -e "${GREEN}✅ 기존 프로세스 정지 완료${NC}"
echo

# 2. 프로젝트 빌드
echo -e "${BLUE}[2/3] 프로젝트 빌드 중...${NC}"
./gradlew clean build -x test

if [ $? -ne 0 ]; then
  echo -e "${RED}❌ 빌드 실패${NC}"
  exit 1
fi

echo -e "${GREEN}✅ 빌드 완료${NC}"
echo

# 3. 애플리케이션 실행
echo -e "${BLUE}[3/3] 애플리케이션 실행 중...${NC}"

# 로그 파일 경로
LOG_FILE="/tmp/enter-server.log"
PID_FILE="/tmp/enter-server.pid"

# 백그라운드 실행
nohup ./gradlew bootRun > "$LOG_FILE" 2>&1 &
APP_PID=$!

# PID 저장
echo $APP_PID > "$PID_FILE"

echo "• 프로세스 ID: $APP_PID"
echo "• 로그 파일: $LOG_FILE"
echo "• PID 파일: $PID_FILE"
echo

# 서버 시작 대기
echo -e "${YELLOW}서버 시작 대기 중 (최대 30초)...${NC}"
COUNTER=0
MAX_WAIT=30

while [ $COUNTER -lt $MAX_WAIT ]; do
  # 8080 포트가 열렸는지 확인
  if lsof -Pi :8080 -sTCP:LISTEN -t >/dev/null 2>&1 ; then
    echo
    echo -e "${GREEN}✅ 서버가 시작되었습니다! (${COUNTER}초 소요)${NC}"
    break
  fi
  
  # 프로세스가 종료되었는지 확인
  if ! kill -0 $APP_PID 2>/dev/null; then
    echo
    echo -e "${RED}❌ 애플리케이션이 시작 중에 종료되었습니다${NC}"
    echo
    echo "최근 로그:"
    tail -30 "$LOG_FILE"
    rm -f "$PID_FILE"
    exit 1
  fi
  
  echo -n "."
  sleep 1
  COUNTER=$((COUNTER+1))
done

if [ $COUNTER -eq $MAX_WAIT ]; then
  echo
  echo -e "${RED}❌ 서버 시작 타임아웃 (30초)${NC}"
  echo
  echo "최근 로그:"
  tail -30 "$LOG_FILE"
  kill $APP_PID 2>/dev/null
  rm -f "$PID_FILE"
  exit 1
fi

echo
echo "======================================"
echo -e "${GREEN}✅ 서버 실행 완료!${NC}"
echo "======================================"
echo
echo "📍 서버 정보:"
echo "   • URL: http://localhost:8080"
echo "   • H2 Console: http://localhost:8080/h2-console"
echo "   • Process ID: $APP_PID"
echo
echo "📝 유용한 명령어:"
echo "   • 로그 실시간 보기: tail -f $LOG_FILE"
echo "   • 서버 상태 확인: lsof -i:8080"
echo "   • 서버 정지: bash stop_service.sh"
echo "   • 또는: kill $APP_PID"
echo
echo "🧪 수동 테스트 예시:"
echo "   # 회원가입"
echo "   curl -X POST http://localhost:8080/api/auth/signup \\"
echo "     -H 'Content-Type: application/json' \\"
echo "     -d '{\"email\":\"test@example.com\",\"password\":\"password123\",\"name\":\"테스트\"}'"
echo
echo "   # 로그인"
echo "   curl -X POST http://localhost:8080/api/auth/signin \\"
echo "     -H 'Content-Type: application/json' \\"
echo "     -d '{\"email\":\"test@example.com\",\"password\":\"password123\"}'"
echo
echo "서버가 백그라운드에서 실행 중입니다."
echo "정지하려면 'bash stop_service.sh' 또는 'kill $APP_PID'를 실행하세요."
echo

