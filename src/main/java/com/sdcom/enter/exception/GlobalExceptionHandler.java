package com.sdcom.enter.exception;

import com.sdcom.enter.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

/**
 * 전역 예외 처리 핸들러
 */
@RestControllerAdvice
public class GlobalExceptionHandler {
  
  private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);
  
  /**
   * 이메일 중복 예외 처리
   */
  @ExceptionHandler(DuplicateEmailException.class)
  public ResponseEntity<ErrorResponse> handleDuplicateEmailException(
      DuplicateEmailException ex,
      HttpServletRequest request
  ) {
    logger.warn("이메일 중복: {}", ex.getMessage());
    
    ErrorResponse errorResponse = new ErrorResponse(
        HttpStatus.CONFLICT.value(),
        "Conflict",
        ex.getMessage(),
        request.getRequestURI()
    );
    
    return ResponseEntity.status(HttpStatus.CONFLICT).body(errorResponse);
  }
  
  /**
   * 사용자 미발견 예외 처리
   */
  @ExceptionHandler(UserNotFoundException.class)
  public ResponseEntity<ErrorResponse> handleUserNotFoundException(
      UserNotFoundException ex,
      HttpServletRequest request
  ) {
    logger.warn("사용자 미발견: {}", ex.getMessage());
    
    ErrorResponse errorResponse = new ErrorResponse(
        HttpStatus.NOT_FOUND.value(),
        "Not Found",
        ex.getMessage(),
        request.getRequestURI()
    );
    
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse);
  }
  
  /**
   * 인증 실패 예외 처리
   */
  @ExceptionHandler({BadCredentialsException.class, AuthenticationException.class})
  public ResponseEntity<ErrorResponse> handleAuthenticationException(
      Exception ex,
      HttpServletRequest request
  ) {
    logger.warn("인증 실패: {}", ex.getMessage());
    
    ErrorResponse errorResponse = new ErrorResponse(
        HttpStatus.UNAUTHORIZED.value(),
        "Unauthorized",
        "이메일 또는 비밀번호가 올바르지 않습니다",
        request.getRequestURI()
    );
    
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errorResponse);
  }
  
  /**
   * 유효성 검증 실패 예외 처리
   */
  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<Map<String, Object>> handleValidationException(
      MethodArgumentNotValidException ex,
      HttpServletRequest request
  ) {
    logger.warn("유효성 검증 실패: {}", ex.getMessage());
    
    Map<String, String> errors = new HashMap<>();
    ex.getBindingResult().getAllErrors().forEach((error) -> {
      String fieldName = ((FieldError) error).getField();
      String errorMessage = error.getDefaultMessage();
      errors.put(fieldName, errorMessage);
    });
    
    Map<String, Object> response = new HashMap<>();
    response.put("status", HttpStatus.BAD_REQUEST.value());
    response.put("error", "Bad Request");
    response.put("message", "유효성 검증에 실패했습니다");
    response.put("errors", errors);
    response.put("path", request.getRequestURI());
    
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
  }
  
  /**
   * 잘못된 인수 예외 처리 (Refresh Token 관련)
   */
  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<ErrorResponse> handleIllegalArgumentException(
      IllegalArgumentException ex,
      HttpServletRequest request
  ) {
    logger.warn("잘못된 요청: {}", ex.getMessage());
    
    ErrorResponse errorResponse = new ErrorResponse(
        HttpStatus.BAD_REQUEST.value(),
        "Bad Request",
        ex.getMessage(),
        request.getRequestURI()
    );
    
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
  }
  
  /**
   * 일반 예외 처리
   */
  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleGlobalException(
      Exception ex,
      HttpServletRequest request
  ) {
    logger.error("서버 오류 발생: ", ex);
    
    ErrorResponse errorResponse = new ErrorResponse(
        HttpStatus.INTERNAL_SERVER_ERROR.value(),
        "Internal Server Error",
        "서버 내부 오류가 발생했습니다",
        request.getRequestURI()
    );
    
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
  }
  
}

