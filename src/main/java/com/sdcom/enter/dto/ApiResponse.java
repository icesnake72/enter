package com.sdcom.enter.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 통합 API 응답 DTO
 * 성공과 실패 응답을 일관된 형식으로 제공합니다.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {
  
  // 성공 여부
  private boolean success;
  
  // 응답 메시지
  private String message;
  
  // 응답 데이터 (제네릭)
  private T data;
  
  /**
   * 성공 응답 (데이터 포함)
   */
  public static <T> ApiResponse<T> success(String message, T data) {
    return new ApiResponse<>(true, message, data);
  }
  
  /**
   * 성공 응답 (메시지만)
   */
  public static <T> ApiResponse<T> success(String message) {
    return new ApiResponse<>(true, message, null);
  }
  
  /**
   * 실패 응답
   */
  public static <T> ApiResponse<T> error(String message) {
    return new ApiResponse<>(false, message, null);
  }
  
  /**
   * 실패 응답 (데이터 포함)
   */
  public static <T> ApiResponse<T> error(String message, T data) {
    return new ApiResponse<>(false, message, data);
  }
  
}

