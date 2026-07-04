package com.caremate.auth.oauth2.service;

import com.caremate.auth.dto.LoginResult;
import com.caremate.auth.oauth2.dto.GoogleAuthUrlResponse;
import com.caremate.auth.oauth2.dto.GoogleTokenResponse;
import com.caremate.auth.oauth2.dto.GoogleUserInfo;
import com.caremate.auth.service.RefreshTokenService;
import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.global.security.JwtTokenProvider;
import com.caremate.member.entity.Member;
import com.caremate.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

/**
 * Google Authorization Code Flow 처리 서비스.
 *
 * ┌─────────────────────────────────────────────────────────┐
 * │  흐름 요약                                               │
 * │  1. buildAuthorizationUrl()  → Google 인증 URL 생성      │
 * │  2. exchangeCode()           → 인가 코드 → 토큰 교환      │
 * │  3. getUserInfo()            → 액세스 토큰 → 사용자 정보  │
 * │  4. loginOrSignup()          → 회원 조회/생성 → JWT 발급  │
 * └─────────────────────────────────────────────────────────┘
 *
 * spring-boot-starter-oauth2-client 의존성 없이 RestClient로 직접 구현한다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GoogleOAuth2Service {

    // ── CSRF 방지용 state 서버 저장 설정 ──────────────────────────────────────────

    private static final String STATE_PREFIX = "oauth2:google:state:";
    private static final Duration STATE_TTL = Duration.ofMinutes(5);

    // ── Google OAuth2 설정값 (@Value 필드 주입) ──────────────────────────────────

    @Value("${oauth2.google.client-id}")
    private String clientId;

    @Value("${oauth2.google.client-secret}")
    private String clientSecret;

    @Value("${oauth2.google.authorization-uri}")
    private String authorizationUri;

    @Value("${oauth2.google.token-uri}")
    private String tokenUri;

    @Value("${oauth2.google.userinfo-uri}")
    private String userinfoUri;

    /** openid profile email */
    @Value("${oauth2.google.scope}")
    private String scope;

    // ── 의존성 (생성자 주입 — Lombok @RequiredArgsConstructor) ─────────────────

    private final MemberRepository   memberRepository;
    private final PasswordEncoder    passwordEncoder;
    private final JwtTokenProvider   jwtTokenProvider;
    private final RefreshTokenService refreshTokenService;
    private final ObjectMapper       objectMapper;  // tools.jackson.databind.ObjectMapper (JacksonConfig 빈)
    private final RestClient         restClient;   // RestClientConfig 빈
    private final StringRedisTemplate redis;       // state 1회용 서버 검증용

    // ── Public API ────────────────────────────────────────────────────────────

    /**
     * Google OAuth2 인증 페이지 URL과 CSRF 방지용 state를 생성한다.
     *
     * 프론트엔드는 state를 sessionStorage에 저장한 뒤 authorizationUrl로 리다이렉트한다.
     * Google 인증 완료 후 콜백 URL에 포함된 state와 비교해 CSRF 공격을 차단해야 한다.
     *
     * @param redirectUri 인증 성공 후 Google이 리다이렉트할 프론트엔드 콜백 URL
     * @return authorizationUrl + state 쌍
     */
    public GoogleAuthUrlResponse buildAuthorizationUrl(String redirectUri) {
        // CSRF 방지용 1회용 랜덤 UUID — Redis에 짧은 TTL로 저장해 콜백 시 서버가 직접 대조·소비한다.
        String state = UUID.randomUUID().toString();
        redis.opsForValue().set(STATE_PREFIX + state, "1", STATE_TTL);

        String url = UriComponentsBuilder.fromUriString(authorizationUri)
                .queryParam("client_id",     clientId)
                .queryParam("redirect_uri",  redirectUri)
                .queryParam("response_type", "code")
                .queryParam("scope",         scope)
                .queryParam("state",         state)
                // select_account: 이미 로그인된 계정이 있어도 선택 화면 표시 (다중 계정 지원)
                .queryParam("prompt",        "select_account")
                .build()
                .toUriString();

        return new GoogleAuthUrlResponse(url, state);
    }

    /**
     * authorize 단계에서 발급한 state를 서버(Redis) 저장값과 대조하고 즉시 소비(삭제)한다.
     *
     * 프론트엔드의 sessionStorage 대조만으로는 콜백 API를 프론트를 거치지 않고 직접 호출하는
     * 경로(login CSRF)를 막을 수 없으므로, 서버 측에서도 1회용 값으로 검증한다.
     *
     * @param state 콜백 요청에 포함된 state 값
     * @throws BusinessException state가 없거나, Redis에 없거나(만료·재사용), 저장값과 다르면 SOCIAL_LOGIN_FAILED
     */
    public void validateAndConsumeState(String state) {
        if (state == null || state.isBlank()) {
            throw new BusinessException(ErrorCode.SOCIAL_LOGIN_FAILED, "유효하지 않은 로그인 요청입니다.");
        }

        String key = STATE_PREFIX + state;
        if (!Boolean.TRUE.equals(redis.hasKey(key))) {
            log.warn("[OAuth2] state 검증 실패 — 만료되었거나 존재하지 않는 state");
            throw new BusinessException(ErrorCode.SOCIAL_LOGIN_FAILED, "로그인 요청이 만료되었거나 이미 사용되었습니다. 다시 시도해주세요.");
        }
        redis.delete(key); // 1회용 — 검증 성공 여부와 무관하게 즉시 소비
    }

    /**
     * Google 인가 코드를 액세스 토큰·ID 토큰으로 교환한다.
     *
     * Google Token Endpoint에 POST 요청을 보내 토큰 응답을 받는다.
     * 인가 코드는 1회만 사용 가능하며, 만료(약 10분) 이후에는 무효이다.
     *
     * @param code        Google이 발급한 인가 코드
     * @param redirectUri 인가 요청 시 사용한 것과 동일한 redirectUri (Google 검증 필수)
     * @return 토큰 응답 (accessToken, idToken 포함)
     */
    public GoogleTokenResponse exchangeCode(String code, String redirectUri) {
        // Google Token Endpoint는 application/x-www-form-urlencoded 형식으로 요청해야 한다
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("code",          code);
        params.add("client_id",     clientId);
        params.add("client_secret", clientSecret);
        params.add("redirect_uri",  redirectUri);
        params.add("grant_type",    "authorization_code");

        try {
            // RestClient로 Google Token Endpoint 호출 후 응답을 String으로 받아 직접 파싱
            // (RestClient의 메시지 컨버터 설정 차이에 무관하게 일관되게 동작하도록 String 경유)
            String json = restClient.post()
                    .uri(tokenUri)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(params)
                    .retrieve()
                    .body(String.class);

            return objectMapper.readValue(json, GoogleTokenResponse.class);

        } catch (RestClientException e) {
            // 4xx(잘못된 코드/만료) 또는 5xx(Google 서버 오류) 응답
            log.error("[OAuth2] Google 토큰 교환 실패: {}", e.getMessage());
            throw new BusinessException(ErrorCode.SOCIAL_LOGIN_FAILED,
                    "유효하지 않거나 만료된 Google 인가 코드입니다.");
        } catch (Exception e) {
            log.error("[OAuth2] Google 토큰 응답 파싱 오류: {}", e.getMessage());
            throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                    "Google 로그인 처리 중 오류가 발생했습니다.");
        }
    }

    /**
     * Google 액세스 토큰으로 사용자 프로필 정보(이메일·이름·sub)를 조회한다.
     *
     * @param accessToken {@link #exchangeCode} 에서 얻은 Google 액세스 토큰
     * @return 사용자 정보 (sub, email, name, emailVerified, picture)
     */
    public GoogleUserInfo getUserInfo(String accessToken) {
        try {
            String json = restClient.get()
                    .uri(userinfoUri)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(String.class);

            return objectMapper.readValue(json, GoogleUserInfo.class);

        } catch (RestClientException e) {
            log.error("[OAuth2] Google 사용자 정보 조회 실패: {}", e.getMessage());
            throw new BusinessException(ErrorCode.SOCIAL_LOGIN_FAILED,
                    "Google 사용자 정보를 가져올 수 없습니다.");
        } catch (Exception e) {
            log.error("[OAuth2] Google 사용자 정보 파싱 오류: {}", e.getMessage());
            throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                    "Google 로그인 처리 중 오류가 발생했습니다.");
        }
    }

    /**
     * Google 사용자 정보로 로그인하거나 신규 CUSTOMER 계정을 생성한다.
     *
     * 처리 우선순위:
     *   1. provider=google, socialId=sub 로 기존 Google 연동 계정 조회 → 로그인
     *   2. 동일 이메일의 기존 이메일 계정 → 계정 탈취 방지를 위해 자동 연동 거부 (예외)
     *   3. 신규 계정 생성 (CUSTOMER 자동 배정) → 로그인
     *
     * 공통 검사:
     *   - 차단(BLOCKED) 계정: 로그인 거부
     *   - 수리점 승인 대기(INACTIVE): 로그인 거부
     *
     * @param userInfo Google UserInfo Endpoint에서 조회한 사용자 정보
     * @return 발급된 JWT 토큰과 회원 정보를 담은 LoginResult
     */
    @Transactional
    public LoginResult loginOrSignup(GoogleUserInfo userInfo) {
        // 이메일 인증 안 된 계정은 신뢰할 수 없으므로 차단
        if (Boolean.FALSE.equals(userInfo.emailVerified())) {
            throw new BusinessException(ErrorCode.SOCIAL_LOGIN_FAILED,
                    "이메일이 인증되지 않은 Google 계정입니다.");
        }

        Member member = resolveOrCreateMember(userInfo);

        // 공통 계정 상태 검사
        if (member.isBlocked()) {
            throw new BusinessException(ErrorCode.MEMBER_BLOCKED);
        }
        if (member.isShopPending()) {
            // 수리점 계정에 Google 연동을 시도한 경우 승인 대기 에러
            throw new BusinessException(ErrorCode.SHOP_NOT_APPROVED);
        }

        // JWT 발급 및 리프레시 토큰 Redis 저장
        String accessToken  = jwtTokenProvider.createAccessToken(
                member.getId(), member.getRole().name(), member.getEmail());
        String refreshToken = jwtTokenProvider.createRefreshToken(
                member.getId(), member.getRole().name(), member.getEmail());
        refreshTokenService.saveRefreshToken(member.getId(), refreshToken);

        return new LoginResult(accessToken, refreshToken, member);
    }

    // ── Private helpers ────────────────────────────────────────────────────────

    /**
     * Google sub 또는 이메일로 기존 회원을 찾거나, 없으면 신규 회원을 생성한다.
     */
    private Member resolveOrCreateMember(GoogleUserInfo userInfo) {
        // 1순위: Google socialId로 기존 연동 계정 조회
        Optional<Member> bySocial =
                memberRepository.findByProviderAndSocialId("google", userInfo.sub());
        if (bySocial.isPresent()) {
            log.debug("[OAuth2] 기존 Google 연동 계정 로그인: memberId={}", bySocial.get().getId());
            return bySocial.get();
        }

        // 2순위: 동일 이메일의 기존 계정 존재 시 자동 연동 거부 — 계정 탈취 방지
        // 연동은 사용자가 직접 로그인 후 마이페이지에서 명시적으로 요청해야 한다.
        Optional<Member> byEmail = memberRepository.findByEmail(userInfo.email());
        if (byEmail.isPresent()) {
            log.warn("[OAuth2] Google 자동 연동 거부 — 이미 이메일/비밀번호로 가입된 계정: email={}", userInfo.email());
            throw new BusinessException(ErrorCode.DUPLICATE_RESOURCE,
                    "이미 이메일/비밀번호로 가입된 계정입니다. 로그인 후 마이페이지에서 Google 연동을 진행해주세요.");
        }

        // 3순위: 신규 CUSTOMER 회원 자동 생성
        // 비밀번호 자리에 BCrypt 인코딩된 랜덤 UUID를 저장해 이메일/비밀번호 직접 로그인을 차단
        String encodedRandomPw = passwordEncoder.encode(UUID.randomUUID().toString());
        Member newMember = Member.createGoogleCustomer(
                userInfo.email(),
                encodedRandomPw,
                userInfo.name(),
                userInfo.sub()
        );
        Member saved = memberRepository.save(newMember);
        log.info("[OAuth2] Google 신규 CUSTOMER 가입: email={}", userInfo.email());
        return saved;
    }
}
