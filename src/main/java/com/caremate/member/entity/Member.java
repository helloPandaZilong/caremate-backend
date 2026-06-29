package com.caremate.member.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "members")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Member {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @Column(name = "password", nullable = false, length = 255)
    private String password; // BCrypt 적용 후 저장

    @Column(name = "name", nullable = false, length = 50)
    private String name;

    @Column(name = "phone", nullable = false, length = 20)
    private String phoneNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private Role role;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private MemberStatus status;

    /**
     * 인증 제공자. 이메일/비밀번호 가입은 "local", Google 로그인은 "google".
     * 소셜 연동 전 기존 이메일 가입 계정은 null → linkGoogle() 호출 시 "google"로 업데이트.
     */
    @Column(name = "provider", length = 20)
    private String provider;

    /**
     * 소셜 로그인 제공자의 고유 사용자 ID.
     * Google의 경우 ID 토큰 또는 userinfo의 "sub" 클레임 값.
     */
    @Column(name = "social_id", length = 255)
    private String socialId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    // provider, socialId 포함 — 기존 팩토리 메서드는 두 필드를 생략해 null로 유지
    @Builder(access = AccessLevel.PRIVATE)
    private Member(String email, String password, String name, String phoneNumber,
                   Role role, MemberStatus status, String provider, String socialId) {
        this.email = email;
        this.password = password;
        this.name = name;
        this.phoneNumber = phoneNumber;
        this.role = role;
        this.status = status;
        this.provider = provider;
        this.socialId = socialId;
    }

    @PrePersist
    private void prePersist() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    private void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    // 고객 계정 생성
    public static Member createCustomer(String email, String password, String name, String phoneNumber) {
        return Member.builder()
                .email(email)
                .password(password)
                .name(name)
                .phoneNumber(phoneNumber)
                .role(Role.CUSTOMER)
                .status(MemberStatus.ACTIVE)
                .build();
    }

    // 수리점 계정 생성
    public static Member createShop(String email, String password, String name, String phoneNumber) {
        return Member.builder()
                .email(email)
                .password(password)
                .name(name)
                .phoneNumber(phoneNumber)
                .role(Role.REPAIR_SHOP)
                .status(MemberStatus.INACTIVE) // 기본값 승인 대기
                .build();
    }

    // 관리자 계정 생성 — DataInitializer에서 서버 시작 시 초기 관리자 생성에 사용
    public static Member createAdmin(String email, String password, String name, String phoneNumber) {
        return Member.builder()
                .email(email)
                .password(password)
                .name(name)
                .phoneNumber(phoneNumber)
                .role(Role.ADMIN)
                .status(MemberStatus.ACTIVE)
                .build();
    }

    /**
     * Google 소셜 로그인 신규 CUSTOMER 계정 생성.
     *
     * Google은 전화번호를 제공하지 않으므로 phoneNumber를 빈 문자열로 초기화한다.
     * 비밀번호는 BCrypt 인코딩된 랜덤 UUID로 채워 이메일/비밀번호 로그인을 차단한다.
     *
     * @param email        Google 계정 이메일
     * @param encodedPw    BCrypt 인코딩된 랜덤 UUID 비밀번호
     * @param name         Google 프로필 표시 이름
     * @param googleSub    Google 고유 사용자 식별자 (sub 클레임)
     */
    public static Member createGoogleCustomer(String email, String encodedPw,
                                               String name, String googleSub) {
        return Member.builder()
                .email(email)
                .password(encodedPw)
                .name(name)
                .phoneNumber("") // Google은 전화번호를 제공하지 않음
                .role(Role.CUSTOMER)
                .status(MemberStatus.ACTIVE)
                .provider("google")
                .socialId(googleSub)
                .build();
    }

    /**
     * 기존 이메일 계정에 Google 소셜 로그인을 연동한다.
     * 이후 이메일/비밀번호 또는 Google 두 방법 모두로 로그인 가능.
     *
     * @param googleSub Google 고유 사용자 식별자 (sub 클레임)
     */
    public void linkGoogle(String googleSub) {
        this.provider = "google";
        this.socialId = googleSub;
    }

    public void approve() {
        this.status = MemberStatus.ACTIVE;
    }

    public void block() {
        this.status = MemberStatus.BLOCKED;
    }

    public void unblock() {
        this.status = MemberStatus.ACTIVE;
    }

    public Boolean isShopPending(){
        return this.role == Role.REPAIR_SHOP && this.status == MemberStatus.INACTIVE;
    }

    public boolean isBlocked() {
        return this.status == MemberStatus.BLOCKED;
    }

    /**
     * 이름과 전화번호를 수정한다.
     * 이메일은 로그인 식별자이므로 변경 불가 — 이 메서드에서 의도적으로 제외.
     *
     * @param name        새 이름
     * @param phoneNumber 새 전화번호
     */
    public void updateProfile(String name, String phoneNumber) {
        this.name = name;
        this.phoneNumber = phoneNumber;
    }

    /**
     * 비밀번호를 변경한다.
     * 호출 전 반드시 BCrypt 인코딩을 완료한 값을 전달해야 한다.
     *
     * @param encodedNewPassword BCrypt 인코딩된 새 비밀번호
     */
    public void updatePassword(String encodedNewPassword) {
        this.password = encodedNewPassword;
    }

}
