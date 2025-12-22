package com.example.DevRoutine.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class KakaoLoginResponse {
    private Long id;
    private String nickname;
    private String email;
    private AuthTokens token;
}
