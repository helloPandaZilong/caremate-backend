-- ================================================================
-- CareMate 테스트용 샘플 데이터
--
-- 전제 조건:
--   1. caremate.sql을 먼저 실행해 테이블과 insurance_products 시드가 존재해야 합니다.
--   2. 백엔드 실행 불필요 — 비밀번호 해시가 이 파일에 하드코딩되어 있습니다.
--
-- 테스트 계정:
--   test@test.com  / 1234qwer!  → CUSTOMER (홍길동)
--   shop@test.com  / 1234qwer!  → REPAIR_SHOP (케어메이트 풍동점)
--   admin@test.com / 1234qwer!  → ADMIN (DataInitializer가 생성, 이 파일에는 없음)
--
-- 주요 테스트 주문 (test@test.com / 풍동점):
--   CM-2026-FLOW-001 : REPAIR_DONE    → 토스 결제 테스트 대상
--   CM-2026-FLOW-002 : PAYMENT_COMPLETED → 보험 청구 테스트 대상 (더미 결제)
--   CM-2026-FLOW-003 : CLAIM_COMPLETED   → 완결 참조 데이터   (더미 결제)
--
-- 테이블 의존 순서:
--   members → repair_shops → shop_operating_hours → repair_orders
--   → payments → member_insurance_policies
--   → insurance_claims → repair_reports → claim_package_logs
--   → settlement_engine_logs
-- ================================================================

-- ──────────────────────────────────────────────────────────────────
-- 0. 재실행 시 기존 테스트 데이터 정리 (FK 역순)
-- ──────────────────────────────────────────────────────────────────
DELETE FROM settlement_engine_logs  WHERE repair_order_id IN (SELECT id FROM (SELECT id FROM repair_orders WHERE repair_shop_id IN (10, 11)) t);
DELETE FROM claim_package_logs      WHERE repair_order_id IN (SELECT id FROM (SELECT id FROM repair_orders WHERE repair_shop_id IN (10, 11)) t);
DELETE FROM repair_reports          WHERE repair_order_id IN (SELECT id FROM (SELECT id FROM repair_orders WHERE repair_shop_id IN (10, 11)) t);
DELETE FROM order_status_histories  WHERE repair_order_id IN (SELECT id FROM (SELECT id FROM repair_orders WHERE repair_shop_id IN (10, 11)) t);
DELETE FROM insurance_claims        WHERE payment_id IN (SELECT id FROM (SELECT id FROM payments WHERE repair_order_id IN (SELECT id FROM (SELECT id FROM repair_orders WHERE repair_shop_id IN (10, 11)) t2)) t);
DELETE FROM payments                WHERE repair_order_id IN (SELECT id FROM (SELECT id FROM repair_orders WHERE repair_shop_id IN (10, 11)) t);
DELETE FROM repair_orders           WHERE repair_shop_id IN (10, 11);
DELETE FROM member_insurance_policies WHERE member_id IN (100, 101, 102, 104);
DELETE FROM monthly_settlements    WHERE repair_shop_id IN (11, 12, 13, 14, 15) AND settlement_month = '2026-06';
DELETE FROM shop_operating_hours   WHERE repair_shop_id IN (10, 11);
DELETE FROM repair_shops           WHERE id IN (10, 11, 12, 13, 14, 15);
DELETE FROM members                WHERE id IN (100, 101, 102, 103, 104, 105, 106, 107, 108, 109);

-- BCrypt("1234qwer!", rounds=10) — 백엔드 실행 없이 독립 실행 가능
SET @pw = '$2b$10$u2RslEQ3UgDygXMBlfHjrOXOYW6wn2RDpB3h1PdsDCjW4e.EU1ADS';

-- ──────────────────────────────────────────────────────────────────
-- 1. 회원
-- ──────────────────────────────────────────────────────────────────
INSERT INTO members (id, email, password, name, phone, role, status, provider, social_id, created_at, updated_at)
VALUES
  (100, 'customer1@test.com', @pw, '김민수',     '010-1234-5678', 'CUSTOMER',    'ACTIVE', 'local', NULL, NOW(), NOW()),
  (101, 'customer2@test.com', @pw, '이지현',     '010-2345-6789', 'CUSTOMER',    'ACTIVE', 'local', NULL, NOW(), NOW()),
  (102, 'customer3@test.com', @pw, '박성훈',     '010-3456-7890', 'CUSTOMER',    'ACTIVE', 'local', NULL, NOW(), NOW()),
  (103, 'shop5@test.com',     @pw, '강수리',     '010-4567-8901', 'REPAIR_SHOP', 'ACTIVE', 'local', NULL, NOW(), NOW()),
  (104, 'test@test.com',      @pw, '홍길동',     '010-0000-0001', 'CUSTOMER',    'ACTIVE', 'local', NULL, NOW(), NOW()),
  (105, 'shop@test.com',      @pw, '테스트수리점','010-0000-0002','REPAIR_SHOP', 'ACTIVE', 'local', NULL, NOW(), NOW());

-- ──────────────────────────────────────────────────────────────────
-- 2. 수리점
-- ──────────────────────────────────────────────────────────────────
INSERT INTO repair_shops (id, member_id, business_number, shop_name, address, latitude, longitude, phone, status, updated_at)
VALUES
  (10, 103, '123-45-67890', '케어메이트 강남점',
   '서울시 강남구 테헤란로 123', 37.5066, 127.0600, '02-1234-5678', 'ACTIVE', NOW()),
  (11, 105, '000-00-00001', '케어메이트 풍동점',
   '경기도 고양시 일산동구 풍동', 37.6834, 126.7700, '02-0000-0001', 'ACTIVE', NOW());

-- ──────────────────────────────────────────────────────────────────
-- 3. 운영시간 (월~금 09:00~18:00, 토 09:00~14:00, 일 휴무)
-- ──────────────────────────────────────────────────────────────────
INSERT INTO shop_operating_hours (repair_shop_id, day_of_week, open_time, close_time, is_closed)
VALUES
  (10, 0, NULL,    NULL,    TRUE),
  (10, 1, '09:00', '18:00', FALSE),
  (10, 2, '09:00', '18:00', FALSE),
  (10, 3, '09:00', '18:00', FALSE),
  (10, 4, '09:00', '18:00', FALSE),
  (10, 5, '09:00', '18:00', FALSE),
  (10, 6, '09:00', '14:00', FALSE),

  (11, 0, NULL,    NULL,    TRUE),
  (11, 1, '09:00', '18:00', FALSE),
  (11, 2, '09:00', '18:00', FALSE),
  (11, 3, '09:00', '18:00', FALSE),
  (11, 4, '09:00', '18:00', FALSE),
  (11, 5, '09:00', '18:00', FALSE),
  (11, 6, '09:00', '14:00', FALSE);

-- ──────────────────────────────────────────────────────────────────
-- 4. 회원 보험 가입 내역
--   insurance_product id:  1=KT파손, 2=KT일반, 3=SKT, 4=LGU+일반, 5=LGU+고급, 6=현대카드(HD), 7=하나카드(HC)
-- ──────────────────────────────────────────────────────────────────
INSERT INTO member_insurance_policies
  (id, member_id, insurance_product_id, provider_type, policy_number,
   start_date, end_date, annual_claim_count, annual_claimed_amount, status, created_at, updated_at)
VALUES
  (1, 100, 3, 'TELECOM', 'SKT-20260101-0100', '2026-01-01', '2026-12-31', 0,      0, 'ACTIVE',  NOW(), NOW()),
  (2, 101, 1, 'TELECOM', 'KT-20260315-0101',  '2026-03-15', '2027-03-14', 1, 150000, 'ACTIVE',  NOW(), NOW()),
  (3, 102, 6, 'CARD',    'HD-20250501-0102',  '2025-05-01', '2026-05-01', 1,  70000, 'EXPIRED', NOW(), NOW()),
  -- test@test.com(홍길동) 테스트용 보험 2개 — FLOW 주문의 insurance_snapshot에서 참조
  (4, 104, 1, 'TELECOM', 'KT-20260101-0104',  '2026-01-01', '2026-12-31', 1, 112500, 'ACTIVE',  NOW(), NOW()),
  (5, 104, 7, 'CARD',    'HC-20260101-0104',  '2026-01-01', '2026-12-31', 1,   7500, 'ACTIVE',  NOW(), NOW());

-- ──────────────────────────────────────────────────────────────────
-- 5. 수리 주문
--   [강남점 기존 데이터]
--   1001: PAYMENT_COMPLETED — 청구 미완료
--   1002: CLAIM_COMPLETED   — 청구 완료
--   1003: CLAIM_COMPLETED   — 청구 완료
--
--   [풍동점 플로우 테스트 — test@test.com / 홍길동]
--   1004: REPAIR_DONE       → 토스 SDK 결제 테스트 대상
--   1005: PAYMENT_COMPLETED → 보험 청구 테스트 대상 (더미 결제 포함)
--   1006: CLAIM_COMPLETED   → 완결 참조 데이터       (더미 결제 포함)
-- ──────────────────────────────────────────────────────────────────
SET @snap_flow = '[{"policyId":4,"providerType":"TELECOM","providerName":"KT","claimOrder":1,"coveragePerIncident":800000,"annualLimit":800000,"annualClaimLimit":3,"selfPayType":"RATE","selfPayAmount":0,"selfPayRate":25.00,"minSelfPayAmount":30000,"claimChannelType":"WEBSITE","claimChannelValue":"https://www.ktphoneins.com"},{"policyId":5,"providerType":"CARD","providerName":"하나카드","claimOrder":2,"coveragePerIncident":100000,"annualLimit":100000,"annualClaimLimit":2,"selfPayType":"FIXED","selfPayAmount":30000,"selfPayRate":0.00,"minSelfPayAmount":0,"claimChannelType":"KAKAO","claimChannelValue":"https://pf.kakao.com/_rxepcj"}]';

INSERT INTO repair_orders
  (id, member_id, repair_shop_id, order_no, damage_description, reserved_visit_at,
   insurance_snapshot, status, rejected_reason, created_at, updated_at)
VALUES
  -- 강남점 기존
  (1001, 100, 10, 'ORD-20260629-001',
   '액정 파손으로 터치 완전 불가, 액정에 검은 얼룩 다수',
   '2026-06-15 10:00:00',
   '[{"productId":2,"productName":"T 올케어플러스6(파손형)","coveragePerIncident":800000}]',
   'PAYMENT_COMPLETED', NULL,
   '2026-06-14 09:00:00', '2026-06-28 10:00:00'),

  (1002, 101, 10, 'ORD-20260629-002',
   '배터리 부풀음으로 인한 충전 불가 및 기기 과열',
   '2026-06-20 14:00:00',
   '[{"productId":1,"productName":"KT 365 폰케어(파손형)","coveragePerIncident":800000}]',
   'CLAIM_COMPLETED', NULL,
   '2026-06-19 08:00:00', '2026-06-27 09:00:00'),

  (1003, 102, 10, 'ORD-20260629-003',
   '후면 카메라 렌즈 파손, 사진 촬영 불가',
   '2026-06-25 11:00:00',
   '[{"productId":6,"productName":"현대카드 폰케어팩","coveragePerIncident":100000}]',
   'CLAIM_COMPLETED', NULL,
   '2026-06-24 07:00:00', '2026-06-26 09:30:00'),

  -- 풍동점 플로우 테스트 (홍길동)
  (1004, 104, 11, 'CM-2026-FLOW-001',
   '[결제 테스트] 액정 파손 및 터치 불량 — 토스 SDK로 결제 진행하는 주문',
   '2026-07-02 10:00:00',
   @snap_flow,
   'REPAIR_DONE', NULL,
   '2026-06-30 09:00:00', '2026-06-30 09:00:00'),

  (1005, 104, 11, 'CM-2026-FLOW-002',
   '[청구 테스트] 배터리 교체 — 결제 완료, 보험 청구 테스트 대상',
   '2026-06-25 10:00:00',
   @snap_flow,
   'PAYMENT_COMPLETED', NULL,
   '2026-06-24 09:00:00', '2026-06-25 11:00:00'),

  (1006, 104, 11, 'CM-2026-FLOW-003',
   '[완결 케이스] 후면 유리 파손 — 청구 패키지까지 완료된 참조 데이터',
   '2026-06-15 10:00:00',
   @snap_flow,
   'CLAIM_COMPLETED', NULL,
   '2026-06-14 09:00:00', '2026-06-16 09:00:00');

-- ──────────────────────────────────────────────────────────────────
-- 6. 수리 리포트
-- ──────────────────────────────────────────────────────────────────
INSERT INTO repair_reports
  (repair_order_id, parts_cost, labor_cost, total_repair_cost, trouble_description, created_at, updated_at)
VALUES
  (1001, 200000, 150000, 350000,
   '액정 파손 및 터치 불가. LCD 모듈과 디지타이저 교체 완료.',
   '2026-06-17 15:00:00', '2026-06-17 15:00:00'),
  (1002, 100000,  80000, 180000,
   '배터리 부풀음. 정품 배터리 교체 및 냉각 패드 처리 완료.',
   '2026-06-22 13:00:00', '2026-06-22 13:00:00'),
  (1003,  50000,  30000,  80000,
   '후면 카메라 렌즈 파손. 렌즈 교체 및 AF 캘리브레이션 완료.',
   '2026-06-26 10:00:00', '2026-06-26 10:00:00'),
  -- 풍동점 플로우
  (1004, 150000, 100000, 250000,
   '전면 액정 파손 및 터치 불량. LCD 모듈 및 디지타이저 교체 완료.',
   '2026-06-30 10:00:00', '2026-06-30 10:00:00'),
  (1005, 200000, 100000, 300000,
   '배터리 부풀음으로 기기 과열. 정품 배터리 교체 완료.',
   '2026-06-25 10:00:00', '2026-06-25 10:00:00'),
  (1006, 100000,  50000, 150000,
   '후면 유리 파손. 후면 유리 모듈 교체 완료.',
   '2026-06-15 10:00:00', '2026-06-15 10:00:00');

-- ──────────────────────────────────────────────────────────────────
-- 7. 결제 (payments)
--   1001~1003: 강남점 기존 더미
--   1005~1006: 풍동점 더미 (payment_key=NULL — 환불 시 PG_CANCEL_FAILED 정상)
-- ──────────────────────────────────────────────────────────────────
INSERT INTO payments
  (id, repair_order_id, member_id, total_paid_amount, expected_refund_amount,
   payment_method, pg_receipt_url, payment_key, paid_at)
VALUES
  (101, 1001, 100, 350000, 280000, 'PG', 'https://pg.example.com/receipt/r1001', NULL, '2026-06-28 09:00:00'),
  (102, 1002, 101, 180000, 150000, 'PG', 'https://pg.example.com/receipt/r1002', NULL, '2026-06-27 08:00:00'),
  (103, 1003, 102,  80000,  70000, 'PG', 'https://pg.example.com/receipt/r1003', NULL, '2026-06-26 07:00:00'),
  -- 풍동점 (KT 225,000 + 하나카드 45,000 = 270,000 환급 예상)
  (104, 1005, 104, 300000, 270000, 'PG', 'https://dashboard.tosspayments.com/payments/dummy-flow-002', NULL, '2026-06-25 11:00:00'),
  -- 풍동점 (KT 112,500 + 하나카드 7,500 = 120,000 환급 예상)
  (105, 1006, 104, 150000, 120000, 'PG', 'https://dashboard.tosspayments.com/payments/dummy-flow-003', NULL, '2026-06-15 11:00:00');

-- ──────────────────────────────────────────────────────────────────
-- 8. 보험 청구
--   [강남점 기존]
--   [풍동점 FLOW-002: CALCULATED — 청구 전]
--   [풍동점 FLOW-003: PACKAGE_READY — 청구 완료]
-- ──────────────────────────────────────────────────────────────────
INSERT INTO insurance_claims
  (payment_id, member_insurance_policy_id, claim_order,
   base_amount, expected_amount, status, claim_month, created_at)
VALUES
  -- 강남점 기존
  (101, 1, 1, 350000, 280000, 'CALCULATED',    '2026-06', NOW()),
  (102, 2, 1, 180000, 150000, 'PACKAGE_READY', '2026-06', NOW()),
  (103, 3, 1,  80000,  70000, 'PACKAGE_READY', '2026-06', NOW()),
  -- FLOW-002: 청구 전 (청구하기 버튼 테스트 대상)
  -- KT: base=300000, 자기부담 25% → expected=225000
  (104, 4, 1, 300000, 225000, 'CALCULATED', '2026-06', NOW()),
  -- 하나카드: base=75000(잔여), 자기부담 30000 고정 → expected=45000
  (104, 5, 2,  75000,  45000, 'CALCULATED', '2026-06', NOW()),
  -- FLOW-003: 청구 완료 (참조용)
  -- KT: base=150000 → expected=112500
  (105, 4, 1, 150000, 112500, 'PACKAGE_READY', '2026-06', NOW()),
  -- 하나카드: base=37500(잔여) → expected=7500
  (105, 5, 2,  37500,   7500, 'PACKAGE_READY', '2026-06', NOW());

-- ──────────────────────────────────────────────────────────────────
-- 9. 청구 패키지 로그
-- ──────────────────────────────────────────────────────────────────
INSERT INTO claim_package_logs (repair_order_id, created_at)
VALUES
  (1002, '2026-06-27 09:00:00'),
  (1003, '2026-06-26 09:30:00'),
  (1006, '2026-06-16 09:00:00');

-- ──────────────────────────────────────────────────────────────────
-- 10. 정산 엔진 실행 이력
-- ──────────────────────────────────────────────────────────────────
SET @in1001 = '{"repairOrderId":1001,"memberId":100,"totalPaidAmount":350000,"paymentMethod":"PG","insuranceClaims":[{"policyId":1,"providerName":"SKT","expectedAmount":280000,"selfPayRate":0.25}]}';
SET @in1002 = '{"repairOrderId":1002,"memberId":101,"totalPaidAmount":180000,"paymentMethod":"PG","insuranceClaims":[{"policyId":2,"providerName":"KT","expectedAmount":150000,"selfPayRate":0.25}]}';
SET @in1003 = '{"repairOrderId":1003,"memberId":102,"totalPaidAmount":80000,"paymentMethod":"PG","insuranceClaims":[{"policyId":3,"providerName":"현대카드","expectedAmount":70000,"selfPayFixed":30000}]}';
SET @in1005 = '{"repairOrderId":1005,"memberId":104,"totalPaidAmount":300000,"paymentMethod":"PG","insuranceClaims":[{"policyId":4,"providerName":"KT","expectedAmount":225000,"selfPayRate":0.25},{"policyId":5,"providerName":"하나카드","expectedAmount":45000,"selfPayFixed":30000}]}';
SET @in1006 = '{"repairOrderId":1006,"memberId":104,"totalPaidAmount":150000,"paymentMethod":"PG","insuranceClaims":[{"policyId":4,"providerName":"KT","expectedAmount":112500,"selfPayRate":0.25},{"policyId":5,"providerName":"하나카드","expectedAmount":7500,"selfPayFixed":30000}]}';

SET @out1001_ok = '{"status":"SUCCESS","processedAt":"2026-06-28T09:05:02","results":[{"claimId":1,"baseAmount":350000,"selfPayAmount":70000,"calculatedAmount":280000,"netRefund":280000}],"totalSettled":280000}';
SET @out1002_ok = '{"status":"SUCCESS","processedAt":"2026-06-27T08:30:01","results":[{"claimId":2,"baseAmount":180000,"selfPayAmount":45000,"calculatedAmount":150000,"netRefund":150000}],"totalSettled":150000}';
SET @out1003_ok = '{"status":"SUCCESS","processedAt":"2026-06-26T09:00:03","results":[{"claimId":3,"baseAmount":80000,"selfPayAmount":30000,"calculatedAmount":70000,"netRefund":70000}],"totalSettled":70000}';
SET @out1005_ok = '{"status":"SUCCESS","processedAt":"2026-06-25T11:00:05","results":[{"claimId":4,"baseAmount":300000,"selfPayAmount":75000,"calculatedAmount":225000},{"claimId":5,"baseAmount":75000,"selfPayAmount":30000,"calculatedAmount":45000}],"totalSettled":270000}';
SET @out1006_ok = '{"status":"SUCCESS","processedAt":"2026-06-15T11:00:05","results":[{"claimId":6,"baseAmount":150000,"selfPayAmount":37500,"calculatedAmount":112500},{"claimId":7,"baseAmount":37500,"selfPayAmount":30000,"calculatedAmount":7500}],"totalSettled":120000}';

SET @fail_timeout   = '{"status":"FAILED","errorCode":"POLICY_FETCH_TIMEOUT","errorMessage":"보험 정책 데이터 조회 타임아웃 (3000ms 초과)","retryable":true}';
SET @fail_policy    = '{"status":"FAILED","errorCode":"INVALID_POLICY_STATUS","errorMessage":"보험 정책이 만료 또는 정지 상태입니다.","retryable":false}';
SET @fail_amount    = '{"status":"FAILED","errorCode":"AMOUNT_MISMATCH","errorMessage":"결제 금액과 청구 금액 합산 불일치.","retryable":false}';
SET @fail_duplicate = '{"status":"FAILED","errorCode":"DUPLICATE_SETTLEMENT","errorMessage":"이미 정산 완료된 내역이 존재합니다.","retryable":false}';
SET @fail_db        = '{"status":"FAILED","errorCode":"DB_CONNECTION_ERROR","errorMessage":"정산 결과 저장 중 데이터베이스 연결 오류.","retryable":true}';

INSERT INTO settlement_engine_logs (repair_order_id, executed_at, input_snapshot, output_snapshot, status)
VALUES
  -- 주문 1001 (실패 5 → 성공 5)
  (1001, '2026-06-01 09:00:00', @in1001, @fail_timeout,   'FAILED'),
  (1001, '2026-06-05 14:00:00', @in1001, @fail_policy,    'FAILED'),
  (1001, '2026-06-10 11:30:00', @in1001, @fail_amount,    'FAILED'),
  (1001, '2026-06-15 08:00:00', @in1001, @fail_db,        'FAILED'),
  (1001, '2026-06-18 16:00:00', @in1001, @fail_timeout,   'FAILED'),
  (1001, '2026-06-20 09:10:00', @in1001, @out1001_ok,     'SUCCESS'),
  (1001, '2026-06-22 10:00:00', @in1001, @out1001_ok,     'SUCCESS'),
  (1001, '2026-06-24 13:00:00', @in1001, @out1001_ok,     'SUCCESS'),
  (1001, '2026-06-26 15:00:00', @in1001, @out1001_ok,     'SUCCESS'),
  (1001, '2026-06-28 09:05:00', @in1001, @out1001_ok,     'SUCCESS'),
  -- 주문 1002
  (1002, '2026-06-03 10:00:00', @in1002, @fail_duplicate, 'FAILED'),
  (1002, '2026-06-07 09:00:00', @in1002, @out1002_ok,     'SUCCESS'),
  (1002, '2026-06-27 08:30:00', @in1002, @out1002_ok,     'SUCCESS'),
  -- 주문 1003
  (1003, '2026-06-02 08:00:00', @in1003, @fail_timeout,   'FAILED'),
  (1003, '2026-06-06 09:30:00', @in1003, @out1003_ok,     'SUCCESS'),
  (1003, '2026-06-26 09:00:00', @in1003, @out1003_ok,     'SUCCESS'),
  -- 풍동점 플로우
  (1005, '2026-06-25 11:00:05', @in1005, @out1005_ok,     'SUCCESS'),
  (1006, '2026-06-15 11:00:05', @in1006, @out1006_ok,     'SUCCESS');

-- ──────────────────────────────────────────────────────────────────
-- 확인 쿼리
-- ──────────────────────────────────────────────────────────────────
SELECT '=== 삽입 결과 확인 ===' AS '';

SELECT 'members'                    AS 테이블, COUNT(*) AS 건수 FROM members                    WHERE id BETWEEN 100 AND 105
UNION ALL
SELECT 'repair_shops',              COUNT(*) FROM repair_shops              WHERE id IN (10, 11)
UNION ALL
SELECT 'shop_operating_hours',      COUNT(*) FROM shop_operating_hours      WHERE repair_shop_id IN (10, 11)
UNION ALL
SELECT 'repair_orders',             COUNT(*) FROM repair_orders             WHERE id IN (1001, 1002, 1003, 1004, 1005, 1006)
UNION ALL
SELECT 'payments',                  COUNT(*) FROM payments                  WHERE id IN (101, 102, 103, 104, 105)
UNION ALL
SELECT 'member_insurance_policies', COUNT(*) FROM member_insurance_policies WHERE id IN (1, 2, 3, 4, 5)
UNION ALL
SELECT 'insurance_claims',          COUNT(*) FROM insurance_claims          WHERE payment_id IN (101, 102, 103, 104, 105)
UNION ALL
SELECT 'repair_reports',            COUNT(*) FROM repair_reports            WHERE repair_order_id IN (1001, 1002, 1003, 1004, 1005, 1006)
UNION ALL
SELECT 'claim_package_logs',        COUNT(*) FROM claim_package_logs        WHERE repair_order_id IN (1002, 1003, 1006)
UNION ALL
SELECT 'settlement_engine_logs',    COUNT(*) FROM settlement_engine_logs    WHERE repair_order_id IN (1001, 1002, 1003, 1005, 1006);

SELECT '' AS '';
SELECT '=== 플로우 테스트 주문 확인 ===' AS '';
SELECT ro.order_no, ro.status, ro.damage_description
FROM repair_orders ro WHERE ro.id IN (1004, 1005, 1006) ORDER BY ro.id;

-- ──────────────────────────────────────────────────────────────────
-- 11. 수수료 청구 관리 테스트 데이터 (2026-06)
--   ※ repair_shops.fee_rate 컬럼은 ddl-auto:update 또는 ALTER로 추가되어야 합니다.
--     (백엔드를 한 번 실행하면 자동 추가, DEFAULT 10)
--   ※ shop5@test.com(ID=103, repair_shop_id=10)은 기존 데이터에 있으므로
--     shop6@test.com을 OVERDUE 테스트 계정으로 사용합니다.
-- ──────────────────────────────────────────────────────────────────

-- 신규 수리점 회원 4개 (REPAIR_SHOP)
INSERT INTO members (id, email, password, name, phone, role, status, provider, social_id, created_at, updated_at)
VALUES
  (106, 'shop2@test.com', @pw, '김민준', '010-1111-2222', 'REPAIR_SHOP', 'ACTIVE', 'local', NULL, NOW(), NOW()),
  (107, 'shop3@test.com', @pw, '이서연', '010-2222-3333', 'REPAIR_SHOP', 'ACTIVE', 'local', NULL, NOW(), NOW()),
  (108, 'shop4@test.com', @pw, '박지훈', '010-3333-4444', 'REPAIR_SHOP', 'ACTIVE', 'local', NULL, NOW(), NOW()),
  (109, 'shop6@test.com', @pw, '최유진', '010-4444-5555', 'REPAIR_SHOP', 'ACTIVE', 'local', NULL, NOW(), NOW());

-- 신규 수리점 4개 (fee_rate: 기본 10, 12, 8, 15)
INSERT INTO repair_shops (id, member_id, business_number, shop_name, address, latitude, longitude, phone, status, updated_at)
VALUES
  (12, 106, '123-45-67891', '강남스마트수리',  '서울 강남구 테헤란로 123',    37.5012750, 127.0396029, '010-1111-2222', 'ACTIVE', NOW()),
  (13, 107, '123-45-67892', '서울폰닥터',      '서울 마포구 홍익로 45',        37.5546787, 126.9241985, '010-2222-3333', 'ACTIVE', NOW()),
  (14, 108, '123-45-67893', '마포핸드폰수리',  '서울 마포구 월드컵북로 60',    37.5694891, 126.9019088, '010-3333-4444', 'ACTIVE', NOW()),
  (15, 109, '123-45-67894', '홍대빠른수리',    '서울 마포구 어울마당로 65',    37.5547826, 126.9224440, '010-4444-5555', 'ACTIVE', NOW());

-- 각 수리점별 수수료율 설정 (fee_rate 컬럼이 존재할 때 적용)
UPDATE repair_shops SET fee_rate = 10 WHERE id = 12;
UPDATE repair_shops SET fee_rate = 12 WHERE id = 13;
UPDATE repair_shops SET fee_rate =  8 WHERE id = 14;
UPDATE repair_shops SET fee_rate = 15 WHERE id = 15;

-- 2026-06 월별 정산 및 수수료 청구 현황 (5개 수리점)
INSERT INTO monthly_settlements
  (repair_shop_id, settlement_month, total_payment_amount, order_count, total_expected_refund_amount,
   billing_status, notified_at, created_at)
VALUES
  -- shop@test.com  → 케어메이트 풍동점  (PENDING  — 미발송)
  (11, '2026-06', 2300000,  5, 0, 'PENDING',  NULL,                                  DATE_SUB(NOW(), INTERVAL 1 MONTH)),
  -- shop2@test.com → 강남스마트수리    (PENDING  — 미발송)
  (12, '2026-06', 3500000,  7, 0, 'PENDING',  NULL,                                  DATE_SUB(NOW(), INTERVAL 1 MONTH)),
  -- shop3@test.com → 서울폰닥터        (NOTIFIED — 청구 발송됨)
  (13, '2026-06', 1800000,  4, 0, 'NOTIFIED', DATE_SUB(NOW(), INTERVAL  7 DAY),      DATE_SUB(NOW(), INTERVAL 1 MONTH)),
  -- shop4@test.com → 마포핸드폰수리    (PAID     — 납부 완료)
  (14, '2026-06', 5200000, 10, 0, 'PAID',     DATE_SUB(NOW(), INTERVAL 14 DAY),      DATE_SUB(NOW(), INTERVAL 1 MONTH)),
  -- shop6@test.com → 홍대빠른수리      (OVERDUE  — 연체)
  (15, '2026-06',  900000,  2, 0, 'OVERDUE',  DATE_SUB(NOW(), INTERVAL 21 DAY),      DATE_SUB(NOW(), INTERVAL 1 MONTH));

SELECT '' AS '';
SELECT '=== 수수료 청구 테스트 데이터 확인 ===' AS '';
SELECT rs.id AS shop_id, rs.shop_name, rs.fee_rate,
       ms.settlement_month, ms.total_payment_amount, ms.order_count,
       ms.billing_status, ms.notified_at
FROM monthly_settlements ms
JOIN repair_shops rs ON rs.id = ms.repair_shop_id
WHERE ms.settlement_month = '2026-06'
ORDER BY ms.repair_shop_id;

COMMIT;
