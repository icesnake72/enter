#!/bin/bash

echo "======================================"
echo "Enter 프로젝트 전체 API 테스트"
echo "======================================"
echo

# 랜덤 이메일 생성 (테스트용)
RANDOM_EMAIL="test_$(date +%s)@example.com"

# 1. 회원가입 테스트 (새 사용자)
echo "1. 회원가입 테스트 (새 사용자)"
echo "-----------------------------------"
echo "테스트 이메일: $RANDOM_EMAIL"
SIGNUP_RESPONSE=$(curl -s -w "\nHTTP_CODE:%{http_code}" -X POST http://localhost:8080/api/auth/signup \
  -H "Content-Type: application/json" \
  -d "{\"email\":\"$RANDOM_EMAIL\",\"password\":\"password123\",\"name\":\"테스트 사용자\"}")

echo "$SIGNUP_RESPONSE"
echo
echo

# 2. 중복 회원가입 테스트 (409 에러 예상)
echo "2. 중복 회원가입 테스트 (409 에러 예상)"
echo "-----------------------------------"
DUPLICATE_RESPONSE=$(curl -s -w "\nHTTP_CODE:%{http_code}" -X POST http://localhost:8080/api/auth/signup \
  -H "Content-Type: application/json" \
  -d "{\"email\":\"$RANDOM_EMAIL\",\"password\":\"password123\",\"name\":\"중복 사용자\"}")

echo "$DUPLICATE_RESPONSE"
echo
echo

# 3. 유효성 검증 실패 테스트 (짧은 비밀번호)
echo "3. 유효성 검증 실패 테스트 (짧은 비밀번호 - 400 에러 예상)"
echo "-----------------------------------"
VALIDATION_RESPONSE=$(curl -s -w "\nHTTP_CODE:%{http_code}" -X POST http://localhost:8080/api/auth/signup \
  -H "Content-Type: application/json" \
  -d '{"email":"short@example.com","password":"123","name":"테스트"}')

echo "$VALIDATION_RESPONSE" | python3 -m json.tool 2>/dev/null || echo "$VALIDATION_RESPONSE"
echo
echo

# 4. 로그인 테스트
echo "4. 로그인 테스트 (신규 사용자)"
echo "-----------------------------------"
SIGNIN_RESPONSE=$(curl -s -X POST http://localhost:8080/api/auth/signin \
  -H "Content-Type: application/json" \
  -d "{\"email\":\"$RANDOM_EMAIL\",\"password\":\"password123\"}")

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

# 5. 잘못된 비밀번호로 로그인 시도 (401 에러 예상)
echo "5. 잘못된 비밀번호로 로그인 시도 (401 에러 예상)"
echo "-----------------------------------"
WRONG_PASSWORD_RESPONSE=$(curl -s -w "\nHTTP_CODE:%{http_code}" -X POST http://localhost:8080/api/auth/signin \
  -H "Content-Type: application/json" \
  -d "{\"email\":\"$RANDOM_EMAIL\",\"password\":\"wrongpassword\"}")

echo "$WRONG_PASSWORD_RESPONSE" | python3 -m json.tool 2>/dev/null || echo "$WRONG_PASSWORD_RESPONSE"
echo
echo

# 6. 보호된 리소스 접근 테스트 (Access Token 사용)
echo "6. 보호된 리소스 접근 테스트 (Access Token 사용)"
echo "-----------------------------------"
TEST_RESPONSE=$(curl -s -w "\nHTTP_CODE:%{http_code}" -X GET http://localhost:8080/api/auth/test \
  -H "Authorization: Bearer $ACCESS_TOKEN")

echo "$TEST_RESPONSE"
echo
echo

# 7. Refresh Token 테스트 (새로운 Access Token 발급)
echo "7. Refresh Token 테스트 (새로운 Access Token 발급)"
echo "-----------------------------------"
REFRESH_RESPONSE=$(curl -s -w "\nHTTP_CODE:%{http_code}" -X POST http://localhost:8080/api/auth/refresh \
  -H "Content-Type: application/json" \
  -d "{\"refreshToken\":\"$REFRESH_TOKEN\"}")

echo "$REFRESH_RESPONSE" | python3 -m json.tool 2>/dev/null || echo "$REFRESH_RESPONSE"
echo
echo

# 새로운 토큰들 추출 (HTTP_CODE 제거)
NEW_ACCESS_TOKEN=$(echo "$REFRESH_RESPONSE" | grep -v "HTTP_CODE" | python3 -c "import sys, json; print(json.load(sys.stdin)['data']['accessToken'])" 2>/dev/null)
NEW_REFRESH_TOKEN=$(echo "$REFRESH_RESPONSE" | grep -v "HTTP_CODE" | python3 -c "import sys, json; print(json.load(sys.stdin)['data']['refreshToken'])" 2>/dev/null)

if [ -n "$NEW_ACCESS_TOKEN" ] && [ -n "$NEW_REFRESH_TOKEN" ]; then
  echo "✅ Refresh Token 갱신 성공!"
  echo "새로운 Access Token: ${NEW_ACCESS_TOKEN:0:50}..."
  echo "새로운 Refresh Token: ${NEW_REFRESH_TOKEN:0:50}..."
  
  # 새로운 Access Token으로 보호된 리소스 접근 테스트
  echo -e "\n새로운 Access Token으로 보호된 리소스 접근 테스트:"
  NEW_TEST_RESPONSE=$(curl -s -w "\nHTTP_CODE:%{http_code}" -X GET http://localhost:8080/api/auth/test \
    -H "Authorization: Bearer $NEW_ACCESS_TOKEN")
  echo "$NEW_TEST_RESPONSE"
else
  echo "❌ Refresh Token 갱신 실패"
fi
echo
echo

# 8. 로그아웃 테스트
echo "8. 로그아웃 테스트"
echo "-----------------------------------"
SIGNOUT_RESPONSE=$(curl -s -w "\nHTTP_CODE:%{http_code}" -X POST http://localhost:8080/api/auth/signout \
  -H "Authorization: Bearer $ACCESS_TOKEN")

echo "$SIGNOUT_RESPONSE"
echo
echo

# 9. 인증 없이 보호된 리소스 접근 시도 (401 에러 예상)
echo "9. 인증 없이 보호된 리소스 접근 시도 (401 에러 예상)"
echo "-----------------------------------"
NO_AUTH_RESPONSE=$(curl -s -w "\nHTTP_CODE:%{http_code}" -X GET http://localhost:8080/api/auth/test)

echo "$NO_AUTH_RESPONSE"
echo
echo

# 10. 잘못된 토큰으로 접근 시도 (401 에러 예상)
echo "10. 잘못된 토큰으로 접근 시도 (401 에러 예상)"
echo "-----------------------------------"
INVALID_TOKEN_RESPONSE=$(curl -s -w "\nHTTP_CODE:%{http_code}" -X GET http://localhost:8080/api/auth/test \
  -H "Authorization: Bearer invalid.token.here")

echo "$INVALID_TOKEN_RESPONSE"
echo
echo

# 11. 무효화된 Refresh Token으로 갱신 시도 (400 에러 예상)
echo "11. 무효화된 Refresh Token으로 갱신 시도 (400 에러 예상)"
echo "-----------------------------------"
INVALID_REFRESH_RESPONSE=$(curl -s -w "\nHTTP_CODE:%{http_code}" -X POST http://localhost:8080/api/auth/refresh \
  -H "Content-Type: application/json" \
  -d "{\"refreshToken\":\"$REFRESH_TOKEN\"}")

echo "$INVALID_REFRESH_RESPONSE" | python3 -m json.tool 2>/dev/null || echo "$INVALID_REFRESH_RESPONSE"
echo
echo

echo "======================================"
echo "✅ 모든 API 테스트 완료!"
echo "======================================"
echo
echo "테스트 요약:"
echo "1. 회원가입 - 신규 사용자"
echo "2. 중복 회원가입 - 409 Conflict 확인"
echo "3. 유효성 검증 - 400 Bad Request 확인"
echo "4. 로그인 - Access Token + Refresh Token 발급"
echo "5. 잘못된 비밀번호 - 401 Unauthorized 확인"
echo "6. 인증된 리소스 접근 - 200 OK (Access Token 사용)"
echo "7. Refresh Token 갱신 - 새로운 토큰 발급"
echo "8. 로그아웃 - Refresh Token 무효화"
echo "9. 인증 없는 접근 - 401 Unauthorized 확인"
echo "10. 잘못된 토큰 - 401 Unauthorized 확인"
echo "11. 무효화된 Refresh Token - 400 Bad Request 확인"

