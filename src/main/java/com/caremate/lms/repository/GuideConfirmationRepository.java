package com.caremate.lms.repository;

import com.caremate.lms.entity.GuideConfirmation;
import com.caremate.lms.entity.GuideType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GuideConfirmationRepository extends JpaRepository<GuideConfirmation, Long> {

    List<GuideConfirmation> findAllByMemberIdIn(List<Long> memberIds);

    void deleteByMemberIdAndGuideType(Long memberId, GuideType guideType);

    void deleteByMemberId(Long memberId);
}
