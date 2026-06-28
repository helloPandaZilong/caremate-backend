package com.caremate.global.config;

import com.caremate.member.entity.Member;
import com.caremate.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@Profile("local")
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

        log.info("[DataInitializer] 기본 관리자 계정 생성 완료. email={} / password={}", ADMIN_EMAIL);
    }
}
