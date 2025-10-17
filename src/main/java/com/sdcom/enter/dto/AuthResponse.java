package com.sdcom.enter.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {
  
  private String accessToken;  // Access Token
  
  private String refreshToken; // Refresh Token
  
  private String type;
  
  private String email;
  
  private String name;
  
  // 기존 생성자 호환성을 위한 생성자
  public AuthResponse(String accessToken, String type, String email, String name) {
    this.accessToken = accessToken;
    this.type = type;
    this.email = email;
    this.name = name;
  }
  
}

