package com.caremate.auth.service;

import com.caremate.auth.dto.*;
import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.global.security.JwtTokenProvider;
import com.caremate.member.entity.Member;
import com.caremate.member.repository.MemberRepository;
import com.caremate.member.support.ShopProfile;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenService refreshTokenService;
    private final ShopProfile shopProfile;
    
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
        return new ShopSignupResponse(member.getId(), member.getStatus().name());
    }

    @Transactional(readOnly = true)
    public boolean isEmailDuplicated(String email){
        return memberRepository.existsByEmail(email);
    }

    // 통합 로그인
    @Transactional(readOnly = true)
    public LoginResult login(LoginRequest req){
        Member member = memberRepository
                .findByEmail(req.getEmail())
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않습니다."));

        if(!passwordEncoder.matches(req.getPassword(), member.getPassword())){
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않습니다.");
        }

        // 수리점 승인 대기 계정
        if(member.isShopPending()){
            throw new BusinessException(ErrorCode.SHOP_NOT_APPROVED);
        }

        // 차단된 계정
        if(member.isBlocked()){
            throw new BusinessException(ErrorCode.FORBIDDEN, "차단된 계정입니다.");
        }

        String accessToken = jwtTokenProvider.createAccessToken(member.getId(), member.getRole().name(), member.getEmail());
        String refreshToken = jwtTokenProvider.createRefreshToken(member.getId(), member.getRole().name(), member.getEmail());
        refreshTokenService.saveRefreshToken(member.getId(), refreshToken);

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
    public void logout(Long memberId, String accessToken){
        refreshTokenService.blacklistRefreshToken(accessToken);
        refreshTokenService.removeRefreshToken(memberId);
    }

    // 중복 이메일 검증 내부 함수
    private void validateEmail(String email){
        if(memberRepository.existsByEmail(email)){
            throw new BusinessException(ErrorCode.DUPLICATE_RESOURCE, "이미 사용 중인 이메일입니다.");
        }
    }
}
