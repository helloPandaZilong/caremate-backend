package com.caremate.insurance.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * [가정/참고용] insurance 도메인(2번) 소유 엔티티 — insurance_products (DDL 4.4).
 *
 * <p>2번이 만들 엔티티다. 여기서는 SubmissionLinkResolver 가 제출 채널을 조회할 수 있도록
 * 필요한 필드만 둔 최소 형태다. 2번 실제 엔티티를 받으면 이 파일은 삭제하고 교체한다.
 * (provider_name, claim_channel_type, claim_channel_value 의 존재만 약속하면 됨)</p>
 */
@Entity
@Table(name = "insurance_products")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InsuranceProduct {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_name", nullable = false, length = 100)
    private String productName;

    @Column(name = "provider_type", nullable = false, length = 20)
    private String providerType;   // TELECOM / CARD

    @Column(name = "provider_name", nullable = false, length = 100)
    private String providerName;   // 예: KT, 하나카드

    /** 제출 채널 종류: WEBSITE(URL) / KAKAO(챗봇) */
    @Column(name = "claim_channel_type", nullable = false, length = 20)
    private String claimChannelType;

    /** WEBSITE면 제출 URL, KAKAO면 챗봇 채널명 */
    @Column(name = "claim_channel_value", nullable = false, length = 255)
    private String claimChannelValue;
}