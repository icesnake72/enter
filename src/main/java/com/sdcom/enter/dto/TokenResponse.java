package com.sdcom.enter.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 토큰 응답 DTO (Access Token 갱신용)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TokenResponse {
  
  private String accessToken;
  
  private String refreshToken;
  
  private String type;
  
}
