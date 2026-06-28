package com.caremate.lms.repository;

import com.caremate.lms.domain.GuideConfirmation;
import com.caremate.lms.domain.GuideType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GuideConfirmationRepository extends JpaRepository<GuideConfirmation, Long> {

    Optional<GuideConfirmation> findByMemberIdAndGuideType(Long memberId, GuideType guideType);

    List<GuideConfirmation> findAllByMemberId(Long memberId);

    boolean existsByMemberIdAndGuideType(Long memberId, GuideType guideType);
}
