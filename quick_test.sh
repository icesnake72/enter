#!/bin/bash

# 빠른 테스트를 위한 스크립트
# 빌드 → 실행 → 테스트 → 정지를 한 번에 수행

echo "======================================"
echo "빠른 테스트 실행"
echo "======================================"
echo

# 기존 서비스 정지
echo "• 기존 서비스 정지 중..."
pkill -f "gradle.*bootRun" 2>/dev/null
sleep 2

# 빌드
echo "• 빌드 중..."
./gradlew clean build -x test -q
if [ $? -ne 0 ]; then
  echo "❌ 빌드 실패"
  exit 1
fi

# 실행
echo "• 서비스 실행 중..."
./gradlew bootRun > /tmp/spring-boot.log 2>&1 &
APP_PID=$!

# 서버 시작 대기
echo "• 서버 시작 대기 중..."
sleep 15

# 테스트
echo "• API 테스트 실행 중..."
bash test_api_full.sh
TEST_RESULT=$?

# 정지
echo "• 서비스 정지 중..."
kill $APP_PID 2>/dev/null
sleep 2
pkill -f "gradle.*bootRun" 2>/dev/null

# 결과
echo
if [ $TEST_RESULT -eq 0 ]; then
  echo "✅ 테스트 성공"
else
  echo "❌ 테스트 실패"
fi

exit $TEST_RESULT

