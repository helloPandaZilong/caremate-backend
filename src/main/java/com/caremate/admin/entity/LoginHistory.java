package com.caremate.admin.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

/**
 * MongoDB에 저장되는 로그인 접속 이력 도큐먼트.
 *
 * caremate_audit 데이터베이스의 login_history 컬렉션에 저장된다.
 * 이메일/비밀번호 로그인과 Google OAuth2 로그인 모두 동일하게 기록한다.
 *
 * memberId 기준으로 조회가 잦으므로 인덱스를 설정하며,
 * loginAt 기준 내림차순으로 최근 기록을 빠르게 가져올 수 있다.
 *
 * @NoArgsConstructor : Spring Data MongoDB가 문서 역직렬화 시 리플렉션으로 기본 생성자를 호출하므로 필수.
 * @AllArgsConstructor : @Builder와 @NoArgsConstructor를 함께 쓸 때 @Builder가 참조할 전체 생성자를 명시적으로 제공.
 */
@Document(collection = "login_history")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginHistory {

    /** MongoDB 자동 생성 문서 ID */
    @Id
    private String id;

    /** 로그인한 회원 PK (MySQL members.id 참조) */
    @Indexed
    private Long memberId;

    /** 로그인한 회원 이름 (존재하지 않는 이메일로 시도한 경우 "알 수 없음") */
    private String name;

    /** 로그인한 회원 이메일 */
    private String email;

    /** 로그인한 회원 역할 (CUSTOMER / REPAIR_SHOP / ADMIN, 이메일 미존재 시 null) */
    private String role;

    /**
     * 요청 IP 주소.
     * 리버스 프록시(Nginx, AWS ALB) 환경에서는 X-Forwarded-For 헤더를 우선 사용한다.
     */
    private String ipAddress;

    /**
     * 클라이언트 User-Agent 문자열.
     * 브라우저명, OS, 기기 구분에 활용된다.
     */
    private String userAgent;

    /**
     * 접속 성공 여부.
     * 비밀번호 불일치·승인 대기·차단 계정 등 모든 실패 케이스에서 false로 기록된다.
     */
    private boolean success;

    /** 로그인 일시 */
    private LocalDateTime loginAt;
}
