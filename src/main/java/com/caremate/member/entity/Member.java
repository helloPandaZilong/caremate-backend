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

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Builder(access = AccessLevel.PRIVATE)
    private Member(String email, String password, String name, String phoneNumber, Role role, MemberStatus status) {
        this.email = email;
        this.password = password;
        this.name = name;
        this.phoneNumber = phoneNumber;
        this.role = role;
        this.status = status;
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

}
