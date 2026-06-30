package com.caremate.lms.dto;

import com.caremate.lms.entity.GuideType;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

// ---------------------------------------------------------------
// 가이드 목록 응답 (수료 여부·정답률 포함)
// ---------------------------------------------------------------
public class LmsDto {

    public record GuideListItemResponse(
        GuideType guideType,
        String title,
        boolean completed,
        Integer score,              // 수료 시 정답률(%), 미수료 시 null
        LocalDateTime confirmedAt   // 수료 시 수료일시, 미수료 시 null
    ) {}

    public record GuideListResponse(
        List<GuideListItemResponse> guides,
        boolean allCompleted        // 2종 모두 수료 여부
    ) {}

    // ---------------------------------------------------------------
    // 가이드 상세 (문서 본문)
    // ---------------------------------------------------------------
    public record GuideDetailResponse(
        GuideType guideType,
        String title,
        String content,
        boolean completed,
        Integer score,
        LocalDateTime confirmedAt
    ) {}

    // ---------------------------------------------------------------
    // 퀴즈 문항 조회 응답 (정답 미포함)
    // ---------------------------------------------------------------
    public record ChoiceResponse(
        int index,
        String text
    ) {}

    public record QuizQuestionResponse(
        int questionNumber,
        String question,
        List<ChoiceResponse> choices
    ) {}

    public record QuizResponse(
        GuideType guideType,
        int totalCount,
        List<QuizQuestionResponse> questions
    ) {}

    // ---------------------------------------------------------------
    // 퀴즈 제출 요청
    // ---------------------------------------------------------------
    /**
     * answers: { questionNumber -> 선택한 choiceIndex }
     * 예: { "1": 2, "2": 1, "3": 0, "4": 2, "5": 1 }
     */
    public record QuizSubmitRequest(
        Map<Integer, Integer> answers
    ) {}

    // ---------------------------------------------------------------
    // 퀴즈 채점 결과 응답
    // ---------------------------------------------------------------
    public record QuizSubmitResponse(
        GuideType guideType,
        int totalCount,
        int correctCount,
        int score,          // 정답률(%) = correctCount * 100 / totalCount
        boolean passed,     // score >= 80
        LocalDateTime confirmedAt  // 수료 성공 시 수료 일시, 실패 시 null
    ) {}

    // ---------------------------------------------------------------
    // 수료 현황 조회 응답
    // ---------------------------------------------------------------
    public record ConfirmationItemResponse(
        GuideType guideType,
        String guideTitle,
        boolean completed,
        Integer score,
        LocalDateTime confirmedAt
    ) {}

    public record ConfirmationStatusResponse(
        Long memberId,
        List<ConfirmationItemResponse> confirmations,
        boolean allCompleted
    ) {}
}
