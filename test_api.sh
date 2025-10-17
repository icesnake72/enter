#!/bin/bash

echo "======================================"
echo "Enter 프로젝트 API 테스트"
echo "======================================"
echo

# 1. 회원가입 테스트
echo "1. 회원가입 테스트"
echo "-----------------------------------"
SIGNUP_RESPONSE=$(curl -s -w "\nHTTP_CODE:%{http_code}" -X POST http://localhost:8080/api/auth/signup \
  -H "Content-Type: application/json" \
  -d '{"email":"demo@example.com","password":"password123","name":"데모 사용자"}')

echo "$SIGNUP_RESPONSE"
echo
echo

# 2. 로그인 테스트
echo "2. 로그인 테스트"
echo "-----------------------------------"
SIGNIN_RESPONSE=$(curl -s -X POST http://localhost:8080/api/auth/signin \
  -H "Content-Type: application/json" \
  -d '{"email":"demo@example.com","password":"password123"}')

echo "$SIGNIN_RESPONSE" | python3 -m json.tool
echo

# Access Token과 Refresh Token 추출
ACCESS_TOKEN=$(echo "$SIGNIN_RESPONSE" | python3 -c "import sys, json; print(json.load(sys.stdin)['data']['accessToken'])" 2>/dev/null)
REFRESH_TOKEN=$(echo "$SIGNIN_RESPONSE" | python3 -c "import sys, json; print(json.load(sys.stdin)['data']['refreshToken'])" 2>/dev/null)

if [ -z "$ACCESS_TOKEN" ] || [ -z "$REFRESH_TOKEN" ]; then
  echo "❌ 로그인 실패: 토큰을 받지 못했습니다"
  exit 1
fi

echo "✅ JWT 토큰 획득 성공!"
echo "Access Token: ${ACCESS_TOKEN:0:50}..."
echo "Refresh Token: ${REFRESH_TOKEN:0:50}..."
echo
echo

# 3. 보호된 리소스 접근 테스트
echo "3. 보호된 리소스 접근 테스트 (인증 필요)"
echo "-----------------------------------"
TEST_RESPONSE=$(curl -s -w "\nHTTP_CODE:%{http_code}" -X GET http://localhost:8080/api/auth/test \
  -H "Authorization: Bearer $ACCESS_TOKEN")

echo "$TEST_RESPONSE"
echo
echo

# 4. 로그아웃 테스트
echo "4. 로그아웃 테스트"
echo "-----------------------------------"
SIGNOUT_RESPONSE=$(curl -s -w "\nHTTP_CODE:%{http_code}" -X POST http://localhost:8080/api/auth/signout \
  -H "Authorization: Bearer $ACCESS_TOKEN")

echo "$SIGNOUT_RESPONSE"
echo
echo

# 5. 인증 없이 보호된 리소스 접근 시도
echo "5. 인증 없이 보호된 리소스 접근 시도 (실패 예상)"
echo "-----------------------------------"
NO_AUTH_RESPONSE=$(curl -s -w "\nHTTP_CODE:%{http_code}" -X GET http://localhost:8080/api/auth/test)

echo "$NO_AUTH_RESPONSE"
echo
echo

# 6. Refresh Token 테스트
echo "6. Refresh Token 테스트"
echo "-----------------------------------"
REFRESH_RESPONSE=$(curl -s -w "\nHTTP_CODE:%{http_code}" -X POST http://localhost:8080/api/auth/refresh \
  -H "Content-Type: application/json" \
  -d "{\"refreshToken\":\"$REFRESH_TOKEN\"}")

echo "$REFRESH_RESPONSE"
echo
echo

echo "======================================"
echo "✅ 모든 API 테스트 완료!"
echo "======================================"

