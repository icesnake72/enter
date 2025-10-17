#!/bin/bash

echo "======================================"
echo "Enter 프로젝트 서비스 정지"
echo "======================================"
echo

# 1. Gradle bootRun 프로세스 종료
echo "1. Gradle bootRun 프로세스 확인 중..."
PIDS=$(pgrep -f "gradle.*bootRun")

if [ -z "$PIDS" ]; then
  echo "✅ 실행 중인 Gradle bootRun 프로세스가 없습니다"
else
  echo "발견된 프로세스: $PIDS"
  echo "프로세스 종료 중..."
  pkill -f "gradle.*bootRun"
  sleep 2
  
  # 종료 확인
  if pgrep -f "gradle.*bootRun" > /dev/null; then
    echo "⚠️  프로세스가 응답하지 않아 강제 종료합니다"
    pkill -9 -f "gradle.*bootRun"
    sleep 1
  fi
  
  echo "✅ Gradle bootRun 프로세스 종료 완료"
fi
echo

# 2. 8080 포트에서 실행 중인 Java 프로세스 확인
echo "2. 8080 포트 Java 프로세스 확인 중..."
# Java 프로세스만 확인 (WeChat 같은 다른 앱 제외)
JAVA_PORT_PID=$(lsof -ti:8080 -sTCP:LISTEN 2>/dev/null | while read pid; do
  if ps -p $pid | grep -q java; then
    echo $pid
  fi
done)

if [ -z "$JAVA_PORT_PID" ]; then
  echo "✅ 8080 포트를 사용 중인 Java 프로세스가 없습니다"
else
  echo "8080 포트 사용 중인 Java 프로세스: $JAVA_PORT_PID"
  echo "프로세스 종료 중..."
  echo $JAVA_PORT_PID | xargs kill -9 2>/dev/null
  echo "✅ Java 프로세스 종료 완료"
fi
echo

# 3. Java 프로세스 확인 (선택사항)
echo "3. Enter 관련 Java 프로세스 확인 중..."
JAVA_PIDS=$(ps aux | grep "com.sdcom.enter.EnterApplication" | grep -v grep | awk '{print $2}')

if [ -z "$JAVA_PIDS" ]; then
  echo "✅ 실행 중인 Enter 애플리케이션이 없습니다"
else
  echo "발견된 Java 프로세스: $JAVA_PIDS"
  echo "프로세스 종료 중..."
  echo $JAVA_PIDS | xargs kill -9 2>/dev/null
  echo "✅ Java 프로세스 종료 완료"
fi
echo

echo "======================================"
echo "✅ 모든 서비스 정지 완료"
echo "======================================"

