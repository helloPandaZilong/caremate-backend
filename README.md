# CareMate — 4번 담당 모듈 (수리점 메인 대시보드 + 주문 접수 워크플로우)

Spring Boot 4.0.7 / Java 21 기준.
**패키지 구조는 케어메이트_5조.md 13장 "패키지 구조 (도메인 중심)"을 그대로 따른다.**

## 패키지 구조

```
com.caremate
├── CaremateShopApplication.java   (4번 모듈 단독 실행용 엔트리포인트)
├── global                          (1번이 구축 예정 — 4번은 임시본으로 대체)
│   ├── response/ApiResponse.java
│   ├── security/AuthUtil.java
│   ├── config/SecurityConfig.java
│   └── exception/ {ErrorCode, BusinessException, GlobalExceptionHandler}
├── shop                           (4번 담당 — repair_shops, shop_operating_hours)
│   ├── entity/   RepairShop, ShopOperatingHours
│   ├── repository/
│   ├── dto/      프로필·운영시간 요청·응답
│   ├── service/  ShopProfileService
│   └── controller/ ShopProfileController
├── order                          (4번 담당 — repair_orders 상태전이, order_images, order_status_histories)
│   ├── entity/   OrderStatus, RepairOrder, OrderImage, OrderStatusHistory
│   ├── repository/
│   ├── dto/      접수 목록/상세/상태전이 요청·응답
│   ├── event/    OrderStatusChangedEvent (3번이 구독)
│   ├── service/  ShopOrderService
│   ├── controller/ ShopOrderController
│   └── scheduler/ NoShowScheduler  (※ 13장에는 batch 패키지 소속으로 분류되어 있으나,
│                                      추천안 v2.4에서 4번 구현으로 명시되어 우선 여기 배치 — 하단 참고)
└── dashboard                      (4번 담당 — 수리점 대시보드, MyBatis)
    ├── dto/      DashboardResponse
    ├── mapper/   ShopDashboardMapper (.java + resources/mapper/ShopDashboardMapper.xml)
    ├── service/  ShopDashboardService
    └── controller/ ShopDashboardController
```

## 13장 구조와의 차이점 / 통합 시 협의 필요 사항

| 항목 | 13장 공식 분류 | 현재 배치 | 비고 |
|---|---|---|---|
| `NoShowScheduler` | `batch` 패키지 (6번 영역, MonthlySettlementBatchJob·PolicyExpireScheduler와 함께) | `order.scheduler` | 추천안 v2.4가 4번 1주차 작업으로 명시. order 워크플로우와 강결합이라 우선 여기 둠. 통합 시 6번과 협의해 `com.caremate.batch`로 패키지만 이동 가능(로직 변경 없음) |
| `global.exception` | `GlobalExceptionHandler, BusinessException, ErrorCode` | 동일 구조로 구현 | 1번이 만드는 실제 버전과 병합 시 ErrorCode enum 값(다른 담당자분 에러코드 포함)만 합치면 됨 |
| `global.response.ApiResponse`, `global.security`, `global.config.SecurityConfig` | 1번 담당 | 4번 모듈 단독 실행을 위한 임시본 | 통합 시 1번 버전으로 교체, 4번 쪽 파일 삭제 |

## 주차별 매핑

| 주차 | 구현 내용 | 관련 파일 |
|---|---|---|
| 1주차 | Entity·Repository 구성, 스케줄러 스텁 | `shop/entity`, `order/entity`, `*/repository` |
| 2주차 | 프로필·운영시간 API, 접수 목록·상세 조회 API | `shop/service`, `shop/controller`, `order/service`(조회 부분) |
| 3주차 | 수락·반려·수리시작 상태 전이, NoShowScheduler 완성 | `order/service`(전이 부분), `order/scheduler/NoShowScheduler` |
| 4주차 | 대시보드 MyBatis 집계 | `dashboard/*` |

## 통합 시 반드시 확인할 것 (⚠️)

1. **AuthUtil** (`global.security`) — `SecurityContextHolder`에서 memberId를 어떤 형태로 꺼낼지 1번과 합의 후 수정.
2. **ApiResponse / SecurityConfig / GlobalExceptionHandler** (`global.*`) — 1번 버전으로 전부 교체.
3. **고객 이름 표시** (`order.service.ShopOrderService.resolveCustomerName`) — 현재 `"고객#{id}"` placeholder. members(1번 소유) 조인 방식 합의 필요.
4. **`repair_orders` / `order_images` Entity** (`order.entity`) — 2번이 INSERT(접수 생성)를 담당. 4번은 상태 전이(UPDATE status/rejected_reason)와 조회만 수행, 그 외 컬럼은 변경하지 않는다.
5. **`OrderStatusChangedEvent`** (`order.event`) — 3번이 `@TransactionalEventListener(phase = AFTER_COMMIT)`으로 구독해 알림을 발송하는 인터페이스. 필드 구성은 3번과 1주차에 최종 합의.
6. **`NoShowScheduler` 패키지 위치** — 위 표 참고, 6번과 협의해 `batch` 패키지로 이동 여부 결정.
7. **`shop.repository.RepairShopRepository`를 `order`/`dashboard` 패키지에서 직접 참조** — cross-domain 의존이 발생하는 부분이라(도메인 간 결합), 추후 인터페이스 분리나 별도 조회 서비스로 정리할 수도 있음(MVP 단계에서는 그대로 둬도 무방).

## 실행 전 준비

```bash
mvn clean package
java -jar target/caremate-shop-0.0.1-SNAPSHOT.jar
```

`application.yml`의 DB 접속 정보를 환경에 맞게 수정하거나 `DB_USERNAME`/`DB_PASSWORD` 환경변수로 주입.
