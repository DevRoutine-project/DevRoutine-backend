package com.example.DevRoutine.auth.api;

import com.example.DevRoutine.auth.dto.KakaoLoginResponse;
import com.example.DevRoutine.auth.service.KakaoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class KakaoAuthController {

    private final KakaoService kakaoService;

    @GetMapping("/callback/kakao")
    public ResponseEntity<KakaoLoginResponse> handleDirectCallback(@RequestParam("code") String code){
        KakaoLoginResponse response = kakaoService.kakaoLogin(code);
        return ResponseEntity.ok(response);
    }

}
