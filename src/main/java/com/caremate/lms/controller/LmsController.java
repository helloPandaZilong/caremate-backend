package com.caremate.lms.controller;

import com.caremate.lms.domain.GuideType;
import com.caremate.lms.dto.LmsDto.*;
import com.caremate.lms.service.LmsService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * LMS 가이드 API (수리점 직원 전용)
 *
 * GET  /api/shop/guides                          — 가이드 목록 (수료 여부·정답률)
 * GET  /api/shop/guides/confirmations            — 직원별 수료 현황
 * GET  /api/shop/guides/{guideType}              — 가이드 문서 본문
 * GET  /api/shop/guides/{guideType}/quiz         — 퀴즈 문항 조회 (정답 미포함)
 * POST /api/shop/guides/{guideType}/quiz/submit  — 퀴즈 제출·채점
 */
@RestController
@RequestMapping("/api/shop/guides")
@PreAuthorize("hasRole('REPAIR_SHOP')")
public class LmsController {

    private final LmsService lmsService;

    public LmsController(LmsService lmsService) {
        this.lmsService = lmsService;
    }

    /**
     * 가이드 목록 조회
     * 2종 가이드 + 현재 로그인 직원의 수료 여부·정답률 포함
     */
    @GetMapping
    public ResponseEntity<GuideListResponse> getGuideList(
        @AuthenticationPrincipal Long memberId
    ) {
        return ResponseEntity.ok(lmsService.getGuideList(memberId));
    }

    /**
     * 수료 현황 조회
     * 반드시 /{guideType} 보다 먼저 매핑되어야 "confirmations"가 경로 변수로 오인되지 않음
     */
    @GetMapping("/confirmations")
    public ResponseEntity<ConfirmationStatusResponse> getConfirmations(
        @AuthenticationPrincipal Long memberId
    ) {
        return ResponseEntity.ok(lmsService.getConfirmationStatus(memberId));
    }

    /**
     * 가이드 문서 본문 조회
     */
    @GetMapping("/{guideType}")
    public ResponseEntity<GuideDetailResponse> getGuideDetail(
        @AuthenticationPrincipal Long memberId,
        @PathVariable GuideType guideType
    ) {
        return ResponseEntity.ok(lmsService.getGuideDetail(memberId, guideType));
    }

    /**
     * 퀴즈 문항 조회 (정답 미포함)
     */
    @GetMapping("/{guideType}/quiz")
    public ResponseEntity<QuizResponse> getQuiz(
        @PathVariable GuideType guideType
    ) {
        return ResponseEntity.ok(lmsService.getQuiz(guideType));
    }

    /**
     * 퀴즈 답안 제출·채점
     * - 정답률 80% 이상 → guide_confirmations INSERT → passed: true
     * - 미만 → passed: false, 재응시 안내
     * - 이미 수료 완료 → 409 Conflict
     */
    @PostMapping("/{guideType}/quiz/submit")
    public ResponseEntity<QuizSubmitResponse> submitQuiz(
        @AuthenticationPrincipal Long memberId,
        @PathVariable GuideType guideType,
        @RequestBody QuizSubmitRequest request
    ) {
        QuizSubmitResponse response = lmsService.submitQuiz(memberId, guideType, request);
        return ResponseEntity.ok(response);
    }
}
