package com.caremate.admin.dto;

import com.caremate.lms.entity.GuideConfirmation;
import com.caremate.lms.entity.GuideType;
import com.caremate.member.entity.Member;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public record LmsShopStatusResponse(
        Long memberId,
        String shopName,
        String email,
        String memberStatus,
        GuideDetail repairReportGuide,
        GuideDetail platformProcessGuide,
        boolean allCompleted
) {
    public record GuideDetail(
            boolean completed,
            Integer score,
            LocalDateTime confirmedAt
    ) {
        static GuideDetail from(GuideConfirmation gc) {
            return new GuideDetail(true, gc.getScore(), gc.getConfirmedAt());
        }

        static GuideDetail empty() {
            return new GuideDetail(false, null, null);
        }
    }

    public static LmsShopStatusResponse of(Member member, String shopName, List<GuideConfirmation> guides) {
        Map<GuideType, GuideConfirmation> byType = guides.stream()
                .collect(Collectors.toMap(GuideConfirmation::getGuideType, g -> g));

        GuideDetail rrgDetail = byType.containsKey(GuideType.REPAIR_REPORT_GUIDE)
                ? GuideDetail.from(byType.get(GuideType.REPAIR_REPORT_GUIDE))
                : GuideDetail.empty();

        GuideDetail ppgDetail = byType.containsKey(GuideType.PLATFORM_PROCESS_GUIDE)
                ? GuideDetail.from(byType.get(GuideType.PLATFORM_PROCESS_GUIDE))
                : GuideDetail.empty();

        return new LmsShopStatusResponse(
                member.getId(),
                shopName != null ? shopName : member.getName(),
                member.getEmail(),
                member.getStatus().name(),
                rrgDetail,
                ppgDetail,
                rrgDetail.completed() && ppgDetail.completed()
        );
    }
}
