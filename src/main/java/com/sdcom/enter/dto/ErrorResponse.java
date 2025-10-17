package com.sdcom.enter.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 에러 응답 DTO
 * ApiResponse와 일관된 형식을 위해 success 필드 추가
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ErrorResponse {
  
  // 성공 여부 (항상 false)
  private boolean success = false;
  
  private LocalDateTime timestamp;
  
  private int status;
  
  private String error;
  
  private String message;
  
  private String path;
  
  public ErrorResponse(int status, String error, String message, String path) {
    this.success = false;
    this.timestamp = LocalDateTime.now();
    this.status = status;
    this.error = error;
    this.message = message;
    this.path = path;
  }
  
}

