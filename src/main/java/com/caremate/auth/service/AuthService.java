package com.caremate.auth.service;

import com.caremate.admin.entity.LoginHistory;
import com.caremate.admin.repository.LoginHistoryRepository;
import com.caremate.auth.dto.*;
import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.global.security.JwtTokenProvider;
import com.caremate.member.entity.Member;
import com.caremate.member.repository.MemberRepository;
import com.caremate.member.support.ShopProfile;
import com.caremate.notification.event.ShopSignupRequestedEvent;
import com.caremate.notification.service.AdminMemberProvider;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final AdminMemberProvider adminMemberProvider;
    private final ApplicationEventPublisher eventPublisher;
    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenService refreshTokenService;
    private final ShopProfile shopProfile;
    private final LoginHistoryRepository loginHistoryRepository;
    
    // 수리 고객 회원가입
    @Transactional
    public Long signupCustomer(CustomerSignupRequest req){
        validateEmail(req.getEmail());
        Member member = Member.createCustomer(
                req.getEmail(),
                passwordEncoder.encode(req.getPassword()),
                req.getName(),
                req.getPhoneNumber()
        );
        return memberRepository.save(member).getId();
    }

    // 수리점 회원가입
    @Transactional
    public ShopSignupResponse signupShop(ShopSignupRequest req){
        validateEmail(req.getEmail());
        if(shopProfile.existByBusinessNumber(req.getBusinessNumber())){
            throw new BusinessException(ErrorCode.DUPLICATE_RESOURCE, "이미 등록된 사업자번호입니다.");
        }
        Member member = memberRepository.save(Member.createShop(
                req.getEmail(),
                passwordEncoder.encode(req.getPassword()),
                req.getName(),
                req.getPhone()
        ));

        shopProfile.createPendingShop(member.getId(),
                new ShopProfile.ShopRegistration(
                        req.getBusinessNumber(),
                        req.getShopName(),
                        req.getAddress(),
                        req.getLatitude(),
                        req.getLongitude(),
                        req.getPhone()
                ));
        adminMemberProvider.findActiveAdminMemberIds()
                .forEach(adminId -> eventPublisher.publishEvent(
                        new ShopSignupRequestedEvent(
                                adminId,
                                member.getId(),
                                req.getShopName(),
                                req.getBusinessNumber()
                        )
                ));

        return new ShopSignupResponse(member.getId(), member.getStatus().name());
    }

    @Transactional(readOnly = true)
    public boolean isEmailDuplicated(String email){
        return memberRepository.existsByEmail(email);
    }

    // 통합 로그인
    @Transactional
    public LoginResult login(LoginRequest req, HttpServletRequest httpRequest){
        // orElseThrow 대신 Optional로 받아 실패 이력도 기록할 수 있게 분기 처리
        Optional<Member> memberOpt = memberRepository.findByEmail(req.getEmail());

        // 이메일이 존재하지 않는 경우 — 계정 정보 없이 실패 이력 기록 후 예외
        if(memberOpt.isEmpty()){
            saveLoginHistory(null, req.getEmail(), false, httpRequest);
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않습니다.");
        }

        Member member = memberOpt.get();

        // 비밀번호 불일치 — 실패 이력 기록 후 예외
        if(!passwordEncoder.matches(req.getPassword(), member.getPassword())){
            saveLoginHistory(member, req.getEmail(), false, httpRequest);
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않습니다.");
        }

        // 수리점 승인 대기 계정 — 실패 이력 기록 후 예외
        if(member.isShopPending()){
            saveLoginHistory(member, req.getEmail(), false, httpRequest);
            throw new BusinessException(ErrorCode.SHOP_NOT_APPROVED);
        }

        // 차단된 계정 — 실패 이력 기록 후 예외
        if(member.isBlocked()){
            saveLoginHistory(member, req.getEmail(), false, httpRequest);
            throw new BusinessException(ErrorCode.MEMBER_BLOCKED);
        }

        String accessToken = jwtTokenProvider.createAccessToken(member.getId(), member.getRole().name(), member.getEmail());
        String refreshToken = jwtTokenProvider.createRefreshToken(member.getId(), member.getRole().name(), member.getEmail());
        refreshTokenService.saveRefreshToken(member.getId(), refreshToken);

        // 로그인 성공 이력 기록
        saveLoginHistory(member, member.getEmail(), true, httpRequest);

        return new LoginResult(accessToken, refreshToken, member);
    }

    // 토큰 재발급
    @Transactional
    public LoginResult refreshToken(String refreshToken){

        if(refreshToken == null){
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "리프레시 토큰이 없습니다.");
        }
        jwtTokenProvider.validate(refreshToken);

        Long memberId = jwtTokenProvider.getMemberId(refreshToken);
        String stored = refreshTokenService.findRefreshToken(memberId);
        if(stored == null || !stored.equals(refreshToken)){
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "유효하지 않은 리프레시 토큰입니다.");
        }

        Member member = memberRepository
                .findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));

        String newAccessToken = jwtTokenProvider.createAccessToken(member.getId(), member.getRole().name(), member.getEmail());
        String newRefreshToken = jwtTokenProvider.createRefreshToken(member.getId(), member.getRole().name(), member.getEmail());
        refreshTokenService.saveRefreshToken(member.getId(), newRefreshToken);

        return new LoginResult(newAccessToken, newRefreshToken, member);
    }

    // 로그아웃
    @Transactional
    public void logout(Long memberId, String accessToken){
        refreshTokenService.blacklistAccessToken(accessToken);
        refreshTokenService.removeRefreshToken(memberId);
    }

    /**
     * 로그인 접속 이력을 MongoDB에 저장한다.
     *
     * 이메일/비밀번호 로그인(성공·실패 모두)과 Google OAuth2 로그인에서 공통으로 사용한다.
     * 이력 저장 실패는 try-catch로 흡수하여 로그인 흐름에 영향을 주지 않는다.
     *
     * IP는 리버스 프록시(Nginx, AWS ALB) 환경을 고려해 X-Forwarded-For 헤더를 우선 사용한다.
     *
     * @param member          회원 엔티티 (존재하지 않는 이메일로 시도 시 null)
     * @param emailAttempted  로그인 시도에 사용된 이메일
     * @param success         접속 성공 여부
     * @param httpRequest     현재 HTTP 요청 (IP·User-Agent 추출용)
     */
    public void saveLoginHistory(Member member, String emailAttempted,
                                  boolean success, HttpServletRequest httpRequest) {
        try {
            // 리버스 프록시 환경에서는 X-Forwarded-For의 첫 번째 IP가 실제 클라이언트 IP
            String forwarded = httpRequest.getHeader("X-Forwarded-For");
            String ip = (forwarded != null && !forwarded.isBlank())
                    ? forwarded.split(",")[0].trim()
                    : httpRequest.getRemoteAddr();

            String userAgent = httpRequest.getHeader("User-Agent");

            loginHistoryRepository.save(LoginHistory.builder()
                    .memberId(member != null ? member.getId() : null)
                    .name(member != null ? member.getName() : "알 수 없음")
                    .email(member != null ? member.getEmail() : emailAttempted)
                    .role(member != null ? member.getRole().name() : null)
                    .ipAddress(ip)
                    .userAgent(userAgent != null ? userAgent : "unknown")
                    .success(success)
                    .loginAt(LocalDateTime.now())
                    .build());
        } catch (Exception e) {
            log.warn("[LoginHistory] 접속 이력 저장 실패: {}", e.getMessage());
        }
    }

    // 중복 이메일 검증 내부 함수
    private void validateEmail(String email){
        if(memberRepository.existsByEmail(email)){
            throw new BusinessException(ErrorCode.DUPLICATE_RESOURCE, "이미 사용 중인 이메일입니다.");
        }
    }
}
