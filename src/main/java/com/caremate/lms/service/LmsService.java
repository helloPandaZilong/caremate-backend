package com.caremate.lms.service;

import com.caremate.lms.entity.GuideConfirmation;
import com.caremate.lms.entity.GuideType;
import com.caremate.lms.dto.LmsDto.*;
import com.caremate.lms.repository.GuideConfirmationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class LmsService {

    private static final int PASS_SCORE = 80;

    // ---------------------------------------------------------------
    // 정적 콘텐츠 — 가이드 문서
    // ---------------------------------------------------------------
    private record GuideDocument(String title, String content) {}

    private static final Map<GuideType, GuideDocument> GUIDE_DOCUMENTS = Map.of(

        GuideType.REPAIR_REPORT_GUIDE, new GuideDocument(
            "수리 리포트 작성 기준",
            """
            ## 1. 개요
            케어메이트 플랫폼에 등록된 공식 서비스센터는 수리 완료 후 반드시 \
            정형 수리 리포트를 작성해야 합니다. 리포트는 고객 보험 청구 패키지의 \
            핵심 증빙 서류로 사용됩니다.

            ## 2. 필수 입력 항목
            - **부품비**: 교체된 부품의 실제 원가 (원 단위)
            - **공임비**: 수리 작업에 소요된 인건비 (원 단위)
            - **총수리비**: 부품비 + 공임비 합계 (자동 계산)
            - **정비 내용**: 수리한 파손 부위, 교체 부품명, 작업 내용을 구체적으로 기술

            ## 3. 사진 요건
            - 수리 **전** 파손 상태 사진: 최소 1장 이상
            - 수리 **후** 완료 상태 사진: 최소 1장 이상
            - 사진 해상도: 1,000px 이상 / 파일 크기: 장당 10MB 이하
            - 사진 왜곡·필터 적용 금지

            ## 4. 작성 예시
            | 항목 | 예시 |
            |---|---|
            | 부품비 | 180,000원 (LCD 어셈블리 교체) |
            | 공임비 | 30,000원 |
            | 총수리비 | 210,000원 |
            | 정비 내용 | 전면 디스플레이 파손으로 LCD+터치패널 어셈블리 전체 교체 완료 |

            ## 5. 작성 금지 사항
            - 실제 수리하지 않은 항목을 추가 기재하는 행위
            - 부품비·공임비를 실제보다 부풀려 기재하는 행위
            - 타 수리 건의 사진을 유용하는 행위
            - 고객 개인정보(주민등록번호 등) 기재

            ## 6. 리포트 제출과 상태 전이
            리포트 작성 완료 시 해당 접수건의 상태가 **IN_REPAIR → REPAIR_DONE** 으로 \
            자동 전이되며, 고객에게 확정 금액이 고지됩니다.
            """
        ),

        GuideType.PLATFORM_PROCESS_GUIDE, new GuideDocument(
            "플랫폼 A/S 처리 절차 및 부정 처리 주의 안내",
            """
            ## 1. 케어메이트 A/S 처리 전체 흐름

            ```
            고객 접수(RECEIVED)
              → 수리점 수락(ACCEPTED) / 반려(REJECTED)
              → 수리 시작(IN_REPAIR)
              → 리포트 작성 완료(REPAIR_DONE)
              → 고객 인앱 결제(RECEIPT_UPLOADED)
              → 청구 패키지 요청(CLAIM_REQUESTED)
              → 청구 완료 — 패키지 및 제출 링크 안내(CLAIM_COMPLETED)
            ```

            ## 2. 공식센터(수리점)의 역할과 책임
            - 접수 요청을 적시에 수락 또는 반려하고, 반려 시 사유를 명시합니다.
            - 정확하고 사실에 근거한 수리 리포트를 작성합니다.
            - 수리 전·후 사진을 성실히 촬영·등록합니다.
            - 보험사 청구 서류 작성은 플랫폼이 자동으로 패키지화하며, 수리점은 \
              리포트와 사진 등록에만 집중합니다.

            ## 3. 부정 처리 금지 및 제재 안내

            ### 3.1 금지 행위
            | 유형 | 설명 |
            |---|---|
            | 허위 수리 | 수리하지 않은 항목을 수리한 것처럼 리포트에 기재 |
            | 금액 부풀리기 | 실제 부품비·공임비보다 높게 입력 |
            | 사진 조작 | 타 수리 건 또는 편집된 사진 사용 |
            | 허위 영수증 | 실제 결제액과 다른 영수증 발행 |

            ### 3.2 제재 절차
            1. 부정 처리 의심 건 자동 플래그 → 관리자 검토
            2. 1차 경고 → 2차 파트너 계정 정지(INACTIVE) → 3차 영구 탈퇴 처리
            3. 형사 고발 대상 여부는 케어메이트 운영 정책에 따릅니다.

            ## 4. 결제 및 보험 청구 안내
            - 고객은 수리 완료(REPAIR_DONE) 후 인앱에서 **전액 선결제**합니다.
            - 수리점은 미수금 리스크 없이 매출이 즉시 집계됩니다.
            - 보험금은 고객이 보험사 채널(웹사이트·카카오챗봇)에 직접 청구하며, \
              케어메이트 플랫폼은 청구 패키지(리포트+영수증) 생성과 제출 링크 안내까지만 지원합니다.

            ## 5. 노쇼(NO_SHOW) 처리
            - 예약 방문 시간이 경과한 뒤 수리 시작(IN_REPAIR) 전이가 없으면 \
              시스템이 자동으로 **NO_SHOW** 처리합니다.
            - 필요 시 수리점에서 수동으로 NO_SHOW 처리할 수 있습니다.
            """
        )
    );

    // ---------------------------------------------------------------
    // 정적 콘텐츠 — 퀴즈 문항 + 정답 (정답은 서버 내부 전용)
    // ---------------------------------------------------------------
    private record Choice(int index, String text) {}

    private record QuizItem(int questionNumber, String question, List<Choice> choices, int answerIndex) {}

    private static final Map<GuideType, List<QuizItem>> QUIZ_BANK = Map.of(

        GuideType.REPAIR_REPORT_GUIDE, List.of(
            new QuizItem(1,
                "수리 리포트에 필수로 입력해야 하는 항목이 아닌 것은?",
                List.of(new Choice(0, "부품비"), new Choice(1, "공임비"),
                        new Choice(2, "고객 주민등록번호"), new Choice(3, "정비 내용")),
                2),
            new QuizItem(2,
                "수리 사진 요건으로 올바른 것은?",
                List.of(new Choice(0, "수리 전 사진만 촬영하면 된다"),
                        new Choice(1, "수리 전·후 사진을 모두 촬영해야 한다"),
                        new Choice(2, "사진 촬영은 선택 사항이다"),
                        new Choice(3, "수리 후 사진만 촬영하면 된다")),
                1),
            new QuizItem(3,
                "수리 리포트 작성 시 금지 사항에 해당하는 것은?",
                List.of(new Choice(0, "실제 교체한 부품비를 정확히 기재하는 것"),
                        new Choice(1, "수리하지 않은 항목을 추가로 기재하는 것"),
                        new Choice(2, "공임비를 별도 항목으로 기재하는 것"),
                        new Choice(3, "정비 내용을 상세히 기술하는 것")),
                1),
            new QuizItem(4,
                "총수리비는 어떻게 산출되는가?",
                List.of(new Choice(0, "부품비만으로 구성된다"),
                        new Choice(1, "공임비만으로 구성된다"),
                        new Choice(2, "부품비 + 공임비의 합계이다"),
                        new Choice(3, "부품비 + 공임비 + 부가세 합계이다")),
                2),
            new QuizItem(5,
                "수리 리포트 작성 완료 시 접수건의 상태 변화로 올바른 것은?",
                List.of(new Choice(0, "ACCEPTED → REPAIR_DONE"),
                        new Choice(1, "IN_REPAIR → REPAIR_DONE"),
                        new Choice(2, "IN_REPAIR → RECEIPT_UPLOADED"),
                        new Choice(3, "REPAIR_DONE → CLAIM_COMPLETED")),
                1)
        ),

        GuideType.PLATFORM_PROCESS_GUIDE, List.of(
            new QuizItem(1,
                "케어메이트 A/S 처리 순서로 올바른 것은?",
                List.of(new Choice(0, "접수 → 수리 → 수락 → 리포트 → 결제"),
                        new Choice(1, "접수 → 수락 → 수리 → 리포트 → 결제 → 청구"),
                        new Choice(2, "수락 → 접수 → 수리 → 결제 → 청구"),
                        new Choice(3, "접수 → 수리 → 결제 → 수락 → 청구")),
                1),
            new QuizItem(2,
                "수리점이 접수를 반려(REJECTED)할 때 필수로 입력해야 하는 것은?",
                List.of(new Choice(0, "다음 예약 가능 일시"), new Choice(1, "반려 사유"),
                        new Choice(2, "수리 예상 금액"), new Choice(3, "대체 수리점 추천 정보")),
                1),
            new QuizItem(3,
                "보험 청구 관련 부정 처리에 해당하지 않는 것은?",
                List.of(new Choice(0, "실제 수리비보다 높게 금액을 부풀려 입력하는 행위"),
                        new Choice(1, "수리하지 않은 항목을 리포트에 추가 기재하는 행위"),
                        new Choice(2, "고객의 실제 파손 부위를 정확히 리포트에 기재하는 행위"),
                        new Choice(3, "타 수리 건 사진을 유용하는 행위")),
                2),
            new QuizItem(4,
                "케어메이트 플랫폼에서 고객 결제 방식으로 올바른 것은?",
                List.of(new Choice(0, "수리 전 선결제"),
                        new Choice(1, "수리 후 현장 직접 결제"),
                        new Choice(2, "수리 완료 후 인앱 전액 선결제"),
                        new Choice(3, "보험사가 수리점에 직접 지급")),
                2),
            new QuizItem(5,
                "NO_SHOW 처리 기준으로 올바른 것은?",
                List.of(new Choice(0, "고객이 연락 없이 30분 이상 지각하면 즉시 처리"),
                        new Choice(1, "예약 방문 시간 경과 후 IN_REPAIR 전이가 없으면 시스템이 자동 처리"),
                        new Choice(2, "수리점이 직접 고객에게 확인 후 수동으로만 처리"),
                        new Choice(3, "관리자 승인이 있어야만 NO_SHOW 처리 가능")),
                1)
        )
    );

    // ---------------------------------------------------------------
    // 생성자
    // ---------------------------------------------------------------
    private final GuideConfirmationRepository confirmationRepository;

    public LmsService(GuideConfirmationRepository confirmationRepository) {
        this.confirmationRepository = confirmationRepository;
    }

    // ---------------------------------------------------------------
    // 1. 가이드 목록 조회
    // ---------------------------------------------------------------
    public GuideListResponse getGuideList(Long memberId) {
        Map<GuideType, GuideConfirmation> completedMap = getCompletedMap(memberId);

        List<GuideListItemResponse> items = Arrays.stream(GuideType.values())
            .map(type -> {
                GuideConfirmation conf = completedMap.get(type);
                return new GuideListItemResponse(
                    type,
                    GUIDE_DOCUMENTS.get(type).title(),
                    conf != null,
                    conf != null ? conf.getScore()       : null,
                    conf != null ? conf.getConfirmedAt() : null
                );
            })
            .toList();

        boolean allCompleted = items.stream().allMatch(GuideListItemResponse::completed);
        return new GuideListResponse(items, allCompleted);
    }

    // ---------------------------------------------------------------
    // 2. 가이드 상세 (문서 본문)
    // ---------------------------------------------------------------
    public GuideDetailResponse getGuideDetail(Long memberId, GuideType guideType) {
        GuideDocument doc = GUIDE_DOCUMENTS.get(guideType);
        Optional<GuideConfirmation> conf = confirmationRepository.findByMemberIdAndGuideType(memberId, guideType);

        return new GuideDetailResponse(
            guideType,
            doc.title(),
            doc.content(),
            conf.isPresent(),
            conf.map(GuideConfirmation::getScore).orElse(null),
            conf.map(GuideConfirmation::getConfirmedAt).orElse(null)
        );
    }

    // ---------------------------------------------------------------
    // 3. 퀴즈 문항 조회 (정답 미포함)
    // ---------------------------------------------------------------
    public QuizResponse getQuiz(GuideType guideType) {
        List<QuizItem> items = QUIZ_BANK.get(guideType);

        List<QuizQuestionResponse> questions = items.stream()
            .map(item -> new QuizQuestionResponse(
                item.questionNumber(),
                item.question(),
                item.choices().stream()
                    .map(c -> new ChoiceResponse(c.index(), c.text()))
                    .toList()
            ))
            .toList();

        return new QuizResponse(guideType, items.size(), questions);
    }

    // ---------------------------------------------------------------
    // 4. 퀴즈 제출·채점
    // ---------------------------------------------------------------
    @Transactional
    public QuizSubmitResponse submitQuiz(Long memberId, GuideType guideType, QuizSubmitRequest request) {

        if (confirmationRepository.existsByMemberIdAndGuideType(memberId, guideType)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 수료 완료된 가이드입니다: " + guideType);
        }

        List<QuizItem> items = QUIZ_BANK.get(guideType);
        Map<Integer, Integer> answers = request.answers();

        List<Integer> unanswered = items.stream()
            .map(QuizItem::questionNumber)
            .filter(qn -> !answers.containsKey(qn))
            .toList();
        if (!unanswered.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "미응답 문항이 있습니다: " + unanswered);
        }

        long correctCount = items.stream()
            .filter(item -> Objects.equals(answers.get(item.questionNumber()), item.answerIndex()))
            .count();

        int total = items.size();
        int score = (int) (correctCount * 100L / total);
        boolean passed = score >= PASS_SCORE;

        if (passed) {
            GuideConfirmation confirmation = GuideConfirmation.builder()
                    .memberId(memberId)
                    .guideType(guideType)
                    .score(score)
                    .confirmedAt(java.time.LocalDateTime.now())
                    .build();
            confirmationRepository.save(confirmation);
            return new QuizSubmitResponse(guideType, total, (int) correctCount, score, true, confirmation.getConfirmedAt());
        }

        return new QuizSubmitResponse(guideType, total, (int) correctCount, score, false, null);
    }

    // ---------------------------------------------------------------
    // 5. 수료 현황 조회
    // ---------------------------------------------------------------
    public ConfirmationStatusResponse getConfirmationStatus(Long memberId) {
        Map<GuideType, GuideConfirmation> completedMap = getCompletedMap(memberId);

        List<ConfirmationItemResponse> items = Arrays.stream(GuideType.values())
            .map(type -> {
                GuideConfirmation conf = completedMap.get(type);
                return new ConfirmationItemResponse(
                    type,
                    GUIDE_DOCUMENTS.get(type).title(),
                    conf != null,
                    conf != null ? conf.getScore()       : null,
                    conf != null ? conf.getConfirmedAt() : null
                );
            })
            .toList();

        boolean allCompleted = items.stream().allMatch(ConfirmationItemResponse::completed);
        return new ConfirmationStatusResponse(memberId, items, allCompleted);
    }

    // ---------------------------------------------------------------
    // private
    // ---------------------------------------------------------------
    private Map<GuideType, GuideConfirmation> getCompletedMap(Long memberId) {
        return confirmationRepository.findAllByMemberId(memberId).stream()
            .collect(Collectors.toMap(GuideConfirmation::getGuideType, c -> c));
    }
}
