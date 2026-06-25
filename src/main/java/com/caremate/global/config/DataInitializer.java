package com.caremate.global.config;

import com.caremate.member.entity.Member;
import com.caremate.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 서버 시작 시 초기 데이터를 생성하는 컴포넌트.
 * 관리자 계정이 없을 경우 자동으로 기본 계정을 생성합니다.
 *
 * 기본 관리자 계정:
 *   이메일: admin@caremate.com
 *   비밀번호: Admin1234!
 *
 * 운영 환경에서는 이 클래스를 제거하거나 @Profile("local")을 붙여 개발 환경에서만 동작하도록 제한하세요.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private static final String ADMIN_EMAIL    = "admin@test.com";
    private static final String ADMIN_PASSWORD = "1234qwer!";
    private static final String ADMIN_NAME     = "시스템 관리자";
    private static final String ADMIN_PHONE    = "010-0000-0000";

    private final MemberRepository memberRepository;
    private final PasswordEncoder  passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        // 이미 관리자 계정이 존재하면 아무것도 하지 않음 (멱등성 보장)
        if (memberRepository.existsByEmail(ADMIN_EMAIL)) {
            log.info("[DataInitializer] 관리자 계정이 이미 존재합니다. email={}", ADMIN_EMAIL);
            return;
        }

        Member admin = Member.createAdmin(
                ADMIN_EMAIL,
                passwordEncoder.encode(ADMIN_PASSWORD),
                ADMIN_NAME,
                ADMIN_PHONE
        );
        memberRepository.save(admin);

        log.info("[DataInitializer] 기본 관리자 계정 생성 완료. email={} / password={}", ADMIN_EMAIL, ADMIN_PASSWORD);
    }
}
