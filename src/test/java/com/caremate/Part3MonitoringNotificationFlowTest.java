//package com.caremate;
//
//import com.caremate.monitoring.dto.RepairOrderStatusHistoriesResponse;
//import com.caremate.monitoring.dto.TimelineMilestoneResponse;
//import com.caremate.monitoring.service.OrderStatusHistoryQueryPort;
//import com.caremate.monitoring.service.OrderStatusHistoryService;
//import com.caremate.notification.domain.Notification;
//import com.caremate.notification.domain.NotificationType;
//import com.caremate.notification.event.ClaimDispatchSuccessEvent;
//import com.caremate.notification.event.EstimatedClaimNoticeEvent;
//import com.caremate.notification.event.NoShowWarningEvent;
//import com.caremate.notification.event.NotificationEvent;
//import com.caremate.notification.event.OrderAcceptedEvent;
//import com.caremate.notification.event.OrderReceivedEvent;
//import com.caremate.notification.event.PaymentRequestedEvent;
//import com.caremate.notification.listener.NotificationEventListener;
//import com.caremate.notification.repository.NotificationRepository;
//import com.caremate.notification.service.AdminAlertService;
//import com.caremate.notification.service.NotificationLogService;
//import com.caremate.notification.service.NotificationMessageTemplate;
//import com.caremate.notification.service.NotificationService;
//import com.caremate.notification.service.SseEmitterService;
//import com.caremate.order.entity.OrderStatus;
//import com.caremate.order.entity.RepairOrder;
//import com.caremate.order.repository.RepairOrderRepository;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.DisplayName;
//import org.junit.jupiter.api.Nested;
//import org.junit.jupiter.api.Test;
//import org.junit.jupiter.api.extension.ExtendWith;
//import org.junit.jupiter.params.ParameterizedTest;
//import org.junit.jupiter.params.provider.Arguments;
//import org.junit.jupiter.params.provider.MethodSource;
//import org.mockito.Mock;
//import org.mockito.junit.jupiter.MockitoExtension;
//
//import java.time.LocalDateTime;
//import java.time.ZoneOffset;
//import java.util.List;
//import java.util.Optional;
//import java.util.stream.Stream;
//
//import static org.assertj.core.api.Assertions.assertThat;
//import static org.mockito.ArgumentMatchers.any;
//import static org.mockito.Mockito.never;
//import static org.mockito.Mockito.verify;
//import static org.mockito.Mockito.verifyNoInteractions;
//import static org.mockito.Mockito.verifyNoMoreInteractions;
//import static org.mockito.Mockito.when;
//
///**
// * Part3 핵심 검증용 단일 테스트 파일.
// *
// * 검증 범위
// * 1) 수리 고객 진행 타임라인: RECEIVED → ACCEPTED → IN_REPAIR → REPAIR_DONE → PAYMENT_COMPLETED → CLAIM_REQUESTED → CLAIM_COMPLETED
// * 2) 결제대기 화면 기준: REPAIR_DONE은 현재 단계이고 PAYMENT_COMPLETED 이후 단계는 아직 미도달이어야 함
// * 3) 실시간 알림 파이프라인: NotificationEvent → notifications 저장 → SSE dispatch → 발송 로그
// * 4) 노쇼 경고 stale 방지: 예약 후 수리점이 이미 IN_REPAIR로 전이한 경우 NO_SHOW_WARNING 미발송
// *
// * 주의: 현재 zip의 OrderStatus enum에는 DELIVERED/인도완료 상태가 없습니다.
// * 그래서 고객 완료 최종 단계는 명세상 CLAIM_COMPLETED(청구 패키지 완료)로 검증합니다.
// * 팀에서 인도완료 상태를 별도 enum으로 추가한다면 milestones와 테스트 기대값에 DELIVERED를 추가하면 됩니다.
// */
//@ExtendWith(MockitoExtension.class)
//class Part3MonitoringNotificationFlowTest {
//
//    private static final Long CUSTOMER_ID = 10L;
//    private static final Long SHOP_MEMBER_ID = 20L;
//    private static final Long ORDER_ID = 101L;
//    private static final String ORDER_NO = "CM-20260618-0042";
//
//    @Nested
//    @DisplayName("고객 진행 모니터링 타임라인")
//    class MonitoringTimelineTest {
//
//        @Test
//        @DisplayName("비대면 A/S 접수부터 청구 완료까지 핵심 상태가 순서대로 도달 처리된다")
//        void customerTimeline_marksAllCoreStepsReachedUntilClaimCompleted() {
//            LocalDateTime base = LocalDateTime.of(2026, 6, 18, 9, 0);
//            FakeHistoryPort port = new FakeHistoryPort(
//                    new OrderStatusHistoryQueryPort.OrderStatusSummary(ORDER_ID, CUSTOMER_ID, "CLAIM_COMPLETED"),
//                    List.of(
//                            history(1L, "RECEIVED", "RECEIVED", null, "비대면 A/S 접수 완료", base),
//                            history(2L, "RECEIVED", "ACCEPTED", SHOP_MEMBER_ID, "수리점 예약 확정", base.plusMinutes(10)),
//                            history(3L, "ACCEPTED", "IN_REPAIR", SHOP_MEMBER_ID, "수리 시작", base.plusHours(2)),
//                            history(4L, "IN_REPAIR", "REPAIR_DONE", SHOP_MEMBER_ID, "수리 완료 및 결제 요청", base.plusHours(5)),
//                            history(5L, "REPAIR_DONE", "PAYMENT_COMPLETED", CUSTOMER_ID, "고객 결제 완료", base.plusHours(6)),
//                            history(6L, "PAYMENT_COMPLETED", "CLAIM_REQUESTED", CUSTOMER_ID, "청구 패키지 요청", base.plusHours(7)),
//                            history(7L, "CLAIM_REQUESTED", "CLAIM_COMPLETED", null, "청구 패키지 생성 완료", base.plusHours(8))
//                    )
//            );
//            OrderStatusHistoryService service = new OrderStatusHistoryService(port);
//
//            RepairOrderStatusHistoriesResponse response = service.getCustomerStatusHistories(CUSTOMER_ID, ORDER_ID);
//
//            assertThat(response.orderId()).isEqualTo(ORDER_ID);
//            assertThat(response.currentStatus()).isEqualTo("CLAIM_COMPLETED");
//            assertThat(response.histories()).hasSize(7);
//
//            assertThat(response.milestones())
//                    .extracting(TimelineMilestoneResponse::status)
//                    .containsExactly(
//                            "RECEIVED",
//                            "ACCEPTED",
//                            "IN_REPAIR",
//                            "REPAIR_DONE",
//                            "PAYMENT_COMPLETED",
//                            "CLAIM_REQUESTED",
//                            "CLAIM_COMPLETED"
//                    );
//
//            assertThat(response.milestones()).allSatisfy(m -> assertThat(m.reached()).isTrue());
//            assertThat(findMilestone(response, "CLAIM_COMPLETED").current()).isTrue();
//            assertThat(findMilestone(response, "PAYMENT_COMPLETED").reachedAt().getOffset())
//                    .isEqualTo(ZoneOffset.ofHours(9));
//        }
//
//        @Test
//        @DisplayName("REPAIR_DONE은 고객 관점에서 수리완료·결제대기 단계이고 결제완료 이후 단계는 아직 미도달이다")
//        void customerTimeline_whenRepairDone_marksPaymentRequestedStepAsCurrent() {
//            LocalDateTime base = LocalDateTime.of(2026, 6, 18, 9, 0);
//            FakeHistoryPort port = new FakeHistoryPort(
//                    new OrderStatusHistoryQueryPort.OrderStatusSummary(ORDER_ID, CUSTOMER_ID, "REPAIR_DONE"),
//                    List.of(
//                            history(1L, "RECEIVED", "RECEIVED", null, "비대면 A/S 접수 완료", base),
//                            history(2L, "RECEIVED", "ACCEPTED", SHOP_MEMBER_ID, "수리점 예약 확정", base.plusMinutes(10)),
//                            history(3L, "ACCEPTED", "IN_REPAIR", SHOP_MEMBER_ID, "수리 시작", base.plusHours(2)),
//                            history(4L, "IN_REPAIR", "REPAIR_DONE", SHOP_MEMBER_ID, "수리 완료 및 결제 요청", base.plusHours(5))
//                    )
//            );
//            OrderStatusHistoryService service = new OrderStatusHistoryService(port);
//
//            RepairOrderStatusHistoriesResponse response = service.getCustomerStatusHistories(CUSTOMER_ID, ORDER_ID);
//
//            assertThat(findMilestone(response, "REPAIR_DONE").current()).isTrue();
//            assertThat(findMilestone(response, "REPAIR_DONE").reached()).isTrue();
//            assertThat(findMilestone(response, "PAYMENT_COMPLETED").reached()).isFalse();
//            assertThat(findMilestone(response, "CLAIM_COMPLETED").reached()).isFalse();
//        }
//    }
//
//    @Nested
//    @DisplayName("실시간 알림 생성·SSE 발송")
//    class NotificationPipelineTest {
//
//        @Mock NotificationRepository notificationRepository;
//        @Mock SseEmitterService sseEmitterService;
//        @Mock NotificationLogService notificationLogService;
//        @Mock AdminAlertService adminAlertService;
//
//        NotificationService notificationService;
//
//        @BeforeEach
//        void setUp() {
//            notificationService = new NotificationService(
//                    notificationRepository,
//                    new NotificationMessageTemplate(),
//                    sseEmitterService,
//                    notificationLogService,
//                    adminAlertService
//            );
//        }
//
//        @ParameterizedTest(name = "{1}")
//        @MethodSource("com.caremate.Part3MonitoringNotificationFlowTest#coreCustomerNotificationEvents")
//        @DisplayName("고객 핵심 플로우 알림이 notifications 저장 대상으로 생성된다")
//        void notificationService_createsCustomerNotifications_forCoreAsJourney(
//                NotificationEvent event,
//                NotificationType expectedType,
//                String expectedMessageKeyword
//        ) {
//            when(notificationRepository.save(any(Notification.class)))
//                    .thenAnswer(invocation -> invocation.getArgument(0));
//
//            Notification notification = notificationService.create(event);
//
//            assertThat(notification.getMemberId()).isEqualTo(event.recipientMemberId());
//            assertThat(notification.getRepairOrderId()).isEqualTo(event.repairOrderId());
//            assertThat(notification.getType()).isEqualTo(expectedType);
//            assertThat(notification.isRead()).isFalse();
//            assertThat(notification.getMessage()).contains(expectedMessageKeyword);
//            verify(notificationRepository).save(any(Notification.class));
//        }
//
//        @Test
//        @DisplayName("SSE 전송 성공 시 성공 로그를 1회 남기고 재시도하지 않는다")
//        void dispatch_whenSseSuccess_writesSuccessLogOnly() {
//            Notification notification = Notification.create(CUSTOMER_ID, ORDER_ID, NotificationType.PAYMENT_REQUESTED,
//                    "수리가 완료되었습니다. 결제를 진행해 주세요.");
//            when(sseEmitterService.sendToMember(CUSTOMER_ID, notification))
//                    .thenReturn(SseEmitterService.SendResult.success());
//
//            notificationService.dispatch(notification);
//
//            verify(notificationLogService).success(notification, 1);
//            verifyNoMoreInteractions(notificationLogService);
//            verifyNoInteractions(adminAlertService);
//        }
//
//        @Test
//        @DisplayName("SSE 연결이 없는 고객은 NO_EMITTER 로그만 남기고 실패 재시도하지 않는다")
//        void dispatch_whenNoEmitter_writesNoEmitterLogOnly() {
//            Notification notification = Notification.create(CUSTOMER_ID, ORDER_ID, NotificationType.ORDER_ACCEPTED,
//                    "예약이 확정되었습니다.");
//            when(sseEmitterService.sendToMember(CUSTOMER_ID, notification))
//                    .thenReturn(SseEmitterService.SendResult.noEmitter());
//
//            notificationService.dispatch(notification);
//
//            verify(notificationLogService).noEmitter(notification);
//            verifyNoMoreInteractions(notificationLogService);
//            verifyNoInteractions(adminAlertService);
//        }
//
//        @Test
//        @DisplayName("SSE 전송 실패가 계속되면 최대 3회 시도 후 관리자 장애 알림을 만든다")
//        void dispatch_whenSseFailsThreeTimes_writesRetryFailedAndAdminAlert() {
//            Notification notification = Notification.create(CUSTOMER_ID, ORDER_ID, NotificationType.ESTIMATED_CLAIM_NOTICE,
//                    "예상 환급액은 총 595,000원입니다.");
//            when(sseEmitterService.sendToMember(CUSTOMER_ID, notification))
//                    .thenReturn(
//                            SseEmitterService.SendResult.failed("network-1"),
//                            SseEmitterService.SendResult.failed("network-2"),
//                            SseEmitterService.SendResult.failed("network-3")
//                    );
//
//            notificationService.dispatch(notification);
//
//            verify(notificationLogService).retry(notification, 1, "network-1");
//            verify(notificationLogService).retry(notification, 2, "network-2");
//            verify(notificationLogService).failed(notification, 3, "network-3");
//            verify(adminAlertService).createDispatchFailureAlert(notification, "network-3");
//        }
//    }
//
//    @Nested
//    @DisplayName("노쇼 경고 stale 방지")
//    class NoShowWarningStaleGuardTest {
//
//        @Mock NotificationService notificationService;
//        @Mock RepairOrderRepository repairOrderRepository;
//
//        NotificationEventListener listener;
//
//        @BeforeEach
//        void setUp() {
//            listener = new NotificationEventListener(notificationService, repairOrderRepository);
//        }
//
//        @Test
//        @DisplayName("NO_SHOW_WARNING 대상 주문이 이미 IN_REPAIR이면 경고 알림을 생성하지 않는다")
//        void listener_skipsNoShowWarning_whenOrderAlreadyInRepair() {
//            NoShowWarningEvent event = new NoShowWarningEvent(
//                    SHOP_MEMBER_ID,
//                    ORDER_ID,
//                    ORDER_NO,
//                    LocalDateTime.of(2026, 6, 18, 11, 0),
//                    LocalDateTime.of(2026, 6, 18, 13, 0)
//            );
//            when(repairOrderRepository.findById(ORDER_ID))
//                    .thenReturn(Optional.of(repairOrder(OrderStatus.IN_REPAIR)));
//
//            listener.handle(event);
//
//            verify(notificationService, never()).create(any(NotificationEvent.class));
//            verify(notificationService, never()).dispatch(any(Notification.class));
//        }
//
//        @Test
//        @DisplayName("NO_SHOW_WARNING 대상 주문이 아직 ACCEPTED이면 알림을 생성하고 발송한다")
//        void listener_dispatchesNoShowWarning_whenOrderStillAccepted() {
//            NoShowWarningEvent event = new NoShowWarningEvent(
//                    SHOP_MEMBER_ID,
//                    ORDER_ID,
//                    ORDER_NO,
//                    LocalDateTime.of(2026, 6, 18, 11, 0),
//                    LocalDateTime.of(2026, 6, 18, 13, 0)
//            );
//            Notification notification = Notification.create(SHOP_MEMBER_ID, ORDER_ID, NotificationType.NO_SHOW_WARNING,
//                    "고객이 방문했다면 [수리 시작]을 눌러주세요.");
//            when(repairOrderRepository.findById(ORDER_ID))
//                    .thenReturn(Optional.of(repairOrder(OrderStatus.ACCEPTED)));
//            when(notificationService.create(event)).thenReturn(notification);
//
//            listener.handle(event);
//
//            verify(notificationService).create(event);
//            verify(notificationService).dispatch(notification);
//        }
//    }
//
//    static Stream<Arguments> coreCustomerNotificationEvents() {
//        LocalDateTime reservedAt = LocalDateTime.of(2026, 6, 18, 11, 0);
//        return Stream.of(
//                Arguments.of(
//                        new OrderReceivedEvent(CUSTOMER_ID, ORDER_ID, ORDER_NO, "CareMate 강남센터", reservedAt),
//                        NotificationType.ORDER_RECEIVED,
//                        "A/S 접수가 완료"
//                ),
//                Arguments.of(
//                        new OrderAcceptedEvent(CUSTOMER_ID, ORDER_ID, ORDER_NO, "CareMate 강남센터", "서울 강남구", reservedAt),
//                        NotificationType.ORDER_ACCEPTED,
//                        "예약이 확정"
//                ),
//                Arguments.of(
//                        new PaymentRequestedEvent(CUSTOMER_ID, ORDER_ID, ORDER_NO, 700_000),
//                        NotificationType.PAYMENT_REQUESTED,
//                        "결제해 주세요"
//                ),
//                Arguments.of(
//                        new EstimatedClaimNoticeEvent(
//                                CUSTOMER_ID,
//                                ORDER_ID,
//                                ORDER_NO,
//                                595_000,
//                                List.of(
//                                        new EstimatedClaimNoticeEvent.ClaimAmount("TELECOM", "KT", 525_000),
//                                        new EstimatedClaimNoticeEvent.ClaimAmount("CARD", "하나카드", 70_000)
//                                )
//                        ),
//                        NotificationType.ESTIMATED_CLAIM_NOTICE,
//                        "예상 환급액"
//                ),
//                Arguments.of(
//                        new ClaimDispatchSuccessEvent(CUSTOMER_ID, ORDER_ID, ORDER_NO, "https://s3.example/claim-101.pdf"),
//                        NotificationType.CLAIM_DISPATCH_SUCCESS,
//                        "청구 패키지"
//                )
//        );
//    }
//
//    private static OrderStatusHistoryQueryPort.OrderStatusHistoryEntry history(
//            Long id,
//            String previousStatus,
//            String changedStatus,
//            Long changedBy,
//            String note,
//            LocalDateTime changedAt
//    ) {
//        return new OrderStatusHistoryQueryPort.OrderStatusHistoryEntry(
//                id,
//                ORDER_ID,
//                previousStatus,
//                changedStatus,
//                changedBy,
//                note,
//                changedAt
//        );
//    }
//
//    private static TimelineMilestoneResponse findMilestone(RepairOrderStatusHistoriesResponse response, String status) {
//        return response.milestones().stream()
//                .filter(m -> m.status().equals(status))
//                .findFirst()
//                .orElseThrow(() -> new AssertionError("milestone not found: " + status));
//    }
//
//    private static RepairOrder repairOrder(OrderStatus status) {
//        LocalDateTime now = LocalDateTime.of(2026, 6, 18, 10, 0);
//        return RepairOrder.builder()
//                .id(ORDER_ID)
//                .memberId(CUSTOMER_ID)
//                .repairShopId(1L)
//                .orderNo(ORDER_NO)
//                .damageDescription("액정 파손, 터치 불가")
//                .reservedVisitAt(LocalDateTime.of(2026, 6, 18, 11, 0))
//                .insuranceSnapshot("[]")
//                .status(status)
//                .createdAt(now)
//                .updatedAt(now)
//                .build();
//    }
//
//    private static final class FakeHistoryPort implements OrderStatusHistoryQueryPort {
//        private final OrderStatusSummary summary;
//        private final List<OrderStatusHistoryEntry> entries;
//
//        private FakeHistoryPort(OrderStatusSummary summary, List<OrderStatusHistoryEntry> entries) {
//            this.summary = summary;
//            this.entries = entries;
//        }
//
//        @Override
//        public Optional<OrderStatusSummary> findCustomerOrderStatusSummary(Long orderId, Long memberId) {
//            if (!summary.orderId().equals(orderId) || !summary.memberId().equals(memberId)) {
//                return Optional.empty();
//            }
//            return Optional.of(summary);
//        }
//
//        @Override
//        public List<OrderStatusHistoryEntry> findHistories(Long orderId) {
//            return entries.stream()
//                    .filter(e -> e.repairOrderId().equals(orderId))
//                    .toList();
//        }
//    }
//}
