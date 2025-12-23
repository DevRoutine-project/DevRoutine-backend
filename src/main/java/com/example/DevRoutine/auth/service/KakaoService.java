package com.example.DevRoutine.auth.service;

import com.example.DevRoutine.Profile.domain.User;
import com.example.DevRoutine.Profile.repository.UserRepository;
import com.example.DevRoutine.auth.dto.AuthTokens;
import com.example.DevRoutine.auth.dto.KakaoLoginResponse;
import com.example.DevRoutine.auth.dto.KakaoTokenResponseDto;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.HashMap;


@Slf4j
@Service
@RequiredArgsConstructor
public class KakaoService {

    private final UserRepository userRepository;
    private final AuthTokensGenerator authTokensGenerator;

    private final WebClient kauthClient = WebClient.builder()
            .baseUrl("https://kauth.kakao.com")
            .build();

    @Value("${kakao.client_id}")
    private String clientId;

    @Value("${kakao.redirect_uri}")
    private String redirectUri;

    public KakaoLoginResponse kakaoLogin(String code){
        String accessToken = getAccessTokenFromKakao(code);

        HashMap<String, Object> userInfo = getKakaoUserInfo(accessToken);

        KakaoLoginResponse kakaoUserResponse = kakaoUserLogin(userInfo);

        return kakaoUserResponse;
    }

    public String getAccessTokenFromKakao(String code) {

        KakaoTokenResponseDto token = kauthClient.post()
                .uri("/oauth/token")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(
                        BodyInserters.fromFormData("grant_type", "authorization_code")
                                .with("client_id", clientId)
                                .with("redirect_uri", redirectUri)
                                .with("code", code)
                )
                .retrieve()
                .onStatus(
                        status -> status.is4xxClientError() || status.is5xxServerError(),
                        res -> res.bodyToMono(String.class).flatMap(body -> {
                            log.error("[KAKAO TOKEN ERROR] status={}, body={}", res.statusCode(), body);
                            return Mono.error(new RuntimeException("Kakao token request failed"));
                        })
                )
                .bodyToMono(KakaoTokenResponseDto.class)
                .timeout(Duration.ofSeconds(10))
                .block();

        if (token == null || token.getAccessToken() == null) {
            throw new RuntimeException("카카오 토큰 응답 파싱 실패");
        }

//        log.info("[KAKAO TOKEN SUCCESS] access_token={}", token.getAccessToken());

        return token.getAccessToken();
    }

    //2. 토큰으로 카카오 API 호출
    private HashMap<String, Object> getKakaoUserInfo(String accessToken) {
        HashMap<String, Object> userInfo = new HashMap<>();

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        HttpEntity<Void> request = new HttpEntity<>(headers);
        RestTemplate rt = new RestTemplate();

        ResponseEntity<String> response = rt.exchange(
                "https://kapi.kakao.com/v2/user/me",
                HttpMethod.GET,
                request,
                String.class
        );

        log.info("Kakao user info response = {}", response.getBody());

        try {
            ObjectMapper objectMapper = new ObjectMapper();
            JsonNode jsonNode = objectMapper.readTree(response.getBody());

            Long kakaoId = jsonNode.get("id").asLong();

            String email = null;
            JsonNode kakaoAccount = jsonNode.get("kakao_account");
            if (kakaoAccount != null && kakaoAccount.has("email")) {
                email = kakaoAccount.get("email").asText();
            }

            String nickname = null;
            JsonNode properties = jsonNode.get("properties");
            if (properties != null && properties.has("nickname")) {
                nickname = properties.get("nickname").asText();
            }

            userInfo.put("kakaoId", kakaoId);
            userInfo.put("email", email);
            userInfo.put("nickname", nickname);

            return userInfo;

        } catch (Exception e) {
            throw new RuntimeException("카카오 사용자 정보 파싱 실패", e);
        }
    }

    //3. 카카오ID로 회원가입 & 로그인 처리
    private KakaoLoginResponse kakaoUserLogin(HashMap<String, Object> userInfo){

        Long kakaoId = (Long) userInfo.get("kakaoId");
        String kakaoEmail = userInfo.get("email").toString();
        String nickName = userInfo.get("nickname").toString();

        User user = userRepository.findByKakaoid(kakaoId)
                .orElseGet(() -> {
                    User newUser = new User();
                    newUser.setKakaoid(kakaoId);
                    newUser.setEmail(kakaoEmail);
                    newUser.setNickname(nickName);
                    newUser.setLoginType("kakao");
                    return userRepository.save(newUser); // 👉 딱 여기서만 save
                });

        //토큰 생성
        AuthTokens tokens = authTokensGenerator.generate(user.getId().toString());

        return new KakaoLoginResponse(
                user.getId(),
                user.getNickname(),
                user.getEmail(),
                tokens
        );
    }
}
