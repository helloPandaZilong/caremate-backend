package com.caremate.lms.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "guide_confirmations",
        uniqueConstraints = @UniqueConstraint(columnNames = {"member_id", "guide_type"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GuideConfirmation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Enumerated(EnumType.STRING)
    @Column(name = "guide_type", nullable = false, length = 30)
    private GuideType guideType;

    @Column(name = "score", nullable = false)
    private int score; // 퀴즈 정답률 % (80 이상만 저장됨)

    @Column(name = "confirmed_at", nullable = false)
    private LocalDateTime confirmedAt;

    @Builder
    public GuideConfirmation(Long memberId, GuideType guideType, int score, LocalDateTime confirmedAt) {
        this.memberId = memberId;
        this.guideType = guideType;
        this.score = score;
        this.confirmedAt = confirmedAt;
    }
}
