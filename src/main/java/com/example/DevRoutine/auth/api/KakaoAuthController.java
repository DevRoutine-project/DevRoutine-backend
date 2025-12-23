package com.example.DevRoutine.auth.api;

import com.example.DevRoutine.auth.dto.KakaoCodeRequest;
import com.example.DevRoutine.auth.dto.KakaoLoginResponse;
import com.example.DevRoutine.auth.service.KakaoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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

    @PostMapping("/kakao")
    public ResponseEntity<KakaoLoginResponse> kakaoLogin(@RequestBody KakaoCodeRequest request) {

        KakaoLoginResponse response =
                kakaoService.kakaoLogin(request.getCode());

        return ResponseEntity.ok(response);
    }

}
