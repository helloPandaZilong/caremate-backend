package com.caremate.lms.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "guide_confirmations",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_guide_confirmations",
        columnNames = {"member_id", "guide_type"}
    )
)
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
    private Integer score; // 퀴즈 정답률(%) — 80 이상만 INSERT

    @Column(name = "confirmed_at", nullable = false)
    private LocalDateTime confirmedAt;

    protected GuideConfirmation() {}

    public GuideConfirmation(Long memberId, GuideType guideType, Integer score) {
        this.memberId    = memberId;
        this.guideType   = guideType;
        this.score       = score;
        this.confirmedAt = LocalDateTime.now();
    }

    public Long getId()                  { return id; }
    public Long getMemberId()            { return memberId; }
    public GuideType getGuideType()      { return guideType; }
    public Integer getScore()            { return score; }
    public LocalDateTime getConfirmedAt(){ return confirmedAt; }
}
