package com.caremate.lms.repository;

import com.caremate.lms.entity.GuideConfirmation;
import com.caremate.lms.entity.GuideType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GuideConfirmationRepository extends JpaRepository<GuideConfirmation, Long> {

    List<GuideConfirmation> findAllByMemberIdIn(List<Long> memberIds);

    void deleteByMemberIdAndGuideType(Long memberId, GuideType guideType);

    void deleteByMemberId(Long memberId);

    // 고객용 LMS(LmsService)에서 사용
    Optional<GuideConfirmation> findByMemberIdAndGuideType(Long memberId, GuideType guideType);

    List<GuideConfirmation> findAllByMemberId(Long memberId);

    boolean existsByMemberIdAndGuideType(Long memberId, GuideType guideType);
}
