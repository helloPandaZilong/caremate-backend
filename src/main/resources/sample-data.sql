-- ================================================================
-- CareMate 테스트용 샘플 데이터
--
-- 전제 조건:
--   1. caremate.sql을 먼저 실행해 테이블과 insurance_products 시드가 존재해야 합니다.
--   2. 백엔드 실행 불필요 — 비밀번호 해시가 이 파일에 하드코딩되어 있습니다.
--
-- 테스트 계정:
--   user@test.com  / 1234qwer!  → CUSTOMER
--   shop@test.com  / 1234qwer!  → REPAIR_SHOP (케어메이트 풍동점)
--   admin@test.com / 1234qwer!  → ADMIN (DataInitializer가 생성, 이 파일에는 없음)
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
-- repair_shops(10,11)을 참조하는 repair_orders 연쇄 삭제 (FK 역순)
DELETE FROM settlement_engine_logs  WHERE repair_order_id IN (SELECT id FROM (SELECT id FROM repair_orders WHERE repair_shop_id IN (10, 11)) t);
DELETE FROM claim_package_logs      WHERE repair_order_id IN (SELECT id FROM (SELECT id FROM repair_orders WHERE repair_shop_id IN (10, 11)) t);
DELETE FROM repair_reports          WHERE repair_order_id IN (SELECT id FROM (SELECT id FROM repair_orders WHERE repair_shop_id IN (10, 11)) t);
DELETE FROM order_status_histories  WHERE repair_order_id IN (SELECT id FROM (SELECT id FROM repair_orders WHERE repair_shop_id IN (10, 11)) t);
DELETE FROM insurance_claims        WHERE payment_id IN (SELECT id FROM (SELECT id FROM payments WHERE repair_order_id IN (SELECT id FROM (SELECT id FROM repair_orders WHERE repair_shop_id IN (10, 11)) t2)) t);
DELETE FROM payments                WHERE repair_order_id IN (SELECT id FROM (SELECT id FROM repair_orders WHERE repair_shop_id IN (10, 11)) t);
DELETE FROM repair_orders           WHERE repair_shop_id IN (10, 11);
DELETE FROM member_insurance_policies WHERE member_id IN (100, 101, 102, 104);
DELETE FROM shop_operating_hours   WHERE repair_shop_id IN (10, 11);
DELETE FROM repair_shops           WHERE id IN (10, 11);
DELETE FROM members                WHERE id IN (100, 101, 102, 103, 104, 105);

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
  (104, 'user@test.com',      @pw, '홍길동',     '010-0000-0001', 'CUSTOMER',    'ACTIVE', 'local', NULL, NOW(), NOW()),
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
-- 4. 수리 주문 (감사·DLQ 테스트용)
--   1001: PAYMENT_COMPLETED — 청구 미완료
--   1002: CLAIM_COMPLETED   — 청구 완료
--   1003: CLAIM_COMPLETED   — 청구 완료
-- ──────────────────────────────────────────────────────────────────
INSERT INTO repair_orders
  (id, member_id, repair_shop_id, order_no, damage_description, reserved_visit_at,
   insurance_snapshot, status, rejected_reason, created_at, updated_at)
VALUES
  (1001, 100, 10, 'ORD-20260629-001',
   '액정 파손으로 터치 완전 불가, 액정에 검은 얼룩 다수',
   '2026-06-15 10:00:00',
   '[{"productId":2,"productName":"T 올케어플러스6","coveragePerIncident":700000}]',
   'PAYMENT_COMPLETED', NULL,
   '2026-06-14 09:00:00', '2026-06-28 10:00:00'),

  (1002, 101, 10, 'ORD-20260629-002',
   '배터리 부풀음으로 인한 충전 불가 및 기기 과열',
   '2026-06-20 14:00:00',
   '[{"productId":1,"productName":"KT 365 폰케어 2025","coveragePerIncident":800000}]',
   'CLAIM_COMPLETED', NULL,
   '2026-06-19 08:00:00', '2026-06-27 09:00:00'),

  (1003, 102, 10, 'ORD-20260629-003',
   '후면 카메라 렌즈 파손, 사진 촬영 불가',
   '2026-06-25 11:00:00',
   '[{"productId":3,"productName":"현대카드 폰케어팩","coveragePerIncident":100000}]',
   'CLAIM_COMPLETED', NULL,
   '2026-06-24 07:00:00', '2026-06-26 09:30:00');

-- ──────────────────────────────────────────────────────────────────
-- 5. 결제 (payments)
-- ──────────────────────────────────────────────────────────────────
INSERT INTO payments
  (id, repair_order_id, member_id, total_paid_amount, expected_refund_amount,
   payment_method, pg_receipt_url, paid_at)
VALUES
  (101, 1001, 100, 350000, 280000, 'PG', 'https://pg.example.com/receipt/r1001', '2026-06-28 09:00:00'),
  (102, 1002, 101, 180000, 150000, 'PG', 'https://pg.example.com/receipt/r1002', '2026-06-27 08:00:00'),
  (103, 1003, 102,  80000,  70000, 'PG', 'https://pg.example.com/receipt/r1003', '2026-06-26 07:00:00');

-- ──────────────────────────────────────────────────────────────────
-- 6. 회원 보험 가입 내역
--   insurance_product id: 1=KT, 2=SKT, 3=현대카드, 4=하나카드
-- ──────────────────────────────────────────────────────────────────
INSERT INTO member_insurance_policies
  (id, member_id, insurance_product_id, provider_type, policy_number,
   start_date, end_date, annual_claim_count, annual_claimed_amount, status, created_at, updated_at)
VALUES
  (1, 100, 2, 'TELECOM', 'SKT-20260101-0100', '2026-01-01', '2026-12-31', 0,      0, 'ACTIVE',  NOW(), NOW()),
  (2, 101, 1, 'TELECOM', 'KT-20260315-0101',  '2026-03-15', '2027-03-14', 1, 150000, 'ACTIVE',  NOW(), NOW()),
  (3, 102, 3, 'CARD',    'HD-20250501-0102',  '2025-05-01', '2026-05-01', 1,  70000, 'EXPIRED', NOW(), NOW()),
  -- user@test.com 테스트용 보험 2개
  (4, 104, 1, 'TELECOM', 'KT-20260101-0104',  '2026-01-01', '2026-12-31', 0,      0, 'ACTIVE',  NOW(), NOW()),
  (5, 104, 4, 'CARD',    'HC-20260101-0104',  '2026-01-01', '2026-12-31', 0,      0, 'ACTIVE',  NOW(), NOW());

-- ──────────────────────────────────────────────────────────────────
-- 7. 보험 청구
-- ──────────────────────────────────────────────────────────────────
INSERT INTO insurance_claims
  (payment_id, member_insurance_policy_id, claim_order,
   base_amount, expected_amount, status, claim_month, created_at)
VALUES
  (101, 1, 1, 350000, 280000, 'CALCULATED',    '2026-06', NOW()),
  (102, 2, 1, 180000, 150000, 'PACKAGE_READY', '2026-06', NOW()),
  (103, 3, 1,  80000,  70000, 'PACKAGE_READY', '2026-06', NOW());

-- ──────────────────────────────────────────────────────────────────
-- 8. 수리 리포트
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
   '2026-06-26 10:00:00', '2026-06-26 10:00:00');

-- ──────────────────────────────────────────────────────────────────
-- 9. 청구 패키지 로그
-- ──────────────────────────────────────────────────────────────────
INSERT INTO claim_package_logs (repair_order_id, created_at)
VALUES
  (1002, '2026-06-27 09:00:00'),
  (1003, '2026-06-26 09:30:00');

-- ──────────────────────────────────────────────────────────────────
-- 10. 정산 엔진 실행 이력 (25건 — 페이지네이션 테스트용)
-- ──────────────────────────────────────────────────────────────────
SET @in1001 = '{"repairOrderId":1001,"memberId":100,"totalPaidAmount":350000,"paymentMethod":"PG","insuranceClaims":[{"policyId":1,"providerName":"SK텔레콤","expectedAmount":280000,"selfPayRate":0.25}]}';
SET @in1002 = '{"repairOrderId":1002,"memberId":101,"totalPaidAmount":180000,"paymentMethod":"PG","insuranceClaims":[{"policyId":2,"providerName":"KT","expectedAmount":150000,"selfPayRate":0.25}]}';
SET @in1003 = '{"repairOrderId":1003,"memberId":102,"totalPaidAmount":80000,"paymentMethod":"PG","insuranceClaims":[{"policyId":3,"providerName":"현대카드","expectedAmount":70000,"selfPayFixed":30000}]}';

SET @out1001_ok = '{"status":"SUCCESS","processedAt":"2026-06-28T09:05:02","results":[{"claimId":1,"baseAmount":350000,"selfPayAmount":70000,"calculatedAmount":280000,"netRefund":280000}],"totalSettled":280000}';
SET @out1002_ok = '{"status":"SUCCESS","processedAt":"2026-06-27T08:30:01","results":[{"claimId":2,"baseAmount":180000,"selfPayAmount":45000,"calculatedAmount":150000,"netRefund":150000}],"totalSettled":150000}';
SET @out1003_ok = '{"status":"SUCCESS","processedAt":"2026-06-26T09:00:03","results":[{"claimId":3,"baseAmount":80000,"selfPayAmount":30000,"calculatedAmount":70000,"netRefund":70000}],"totalSettled":70000}';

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

  -- 주문 1002 (실패 1 → 성공 7)
  (1002, '2026-06-03 10:00:00', @in1002, @fail_duplicate, 'FAILED'),
  (1002, '2026-06-07 09:00:00', @in1002, @out1002_ok,     'SUCCESS'),
  (1002, '2026-06-11 11:00:00', @in1002, @out1002_ok,     'SUCCESS'),
  (1002, '2026-06-14 14:30:00', @in1002, @out1002_ok,     'SUCCESS'),
  (1002, '2026-06-17 08:30:00', @in1002, @out1002_ok,     'SUCCESS'),
  (1002, '2026-06-21 10:00:00', @in1002, @out1002_ok,     'SUCCESS'),
  (1002, '2026-06-25 09:00:00', @in1002, @out1002_ok,     'SUCCESS'),
  (1002, '2026-06-27 08:30:00', @in1002, @out1002_ok,     'SUCCESS'),

  -- 주문 1003 (실패 1 → 성공 6)
  (1003, '2026-06-02 08:00:00', @in1003, @fail_timeout,   'FAILED'),
  (1003, '2026-06-06 09:30:00', @in1003, @out1003_ok,     'SUCCESS'),
  (1003, '2026-06-12 10:00:00', @in1003, @out1003_ok,     'SUCCESS'),
  (1003, '2026-06-16 13:00:00', @in1003, @out1003_ok,     'SUCCESS'),
  (1003, '2026-06-19 11:00:00', @in1003, @out1003_ok,     'SUCCESS'),
  (1003, '2026-06-23 09:00:00', @in1003, @out1003_ok,     'SUCCESS'),
  (1003, '2026-06-26 09:00:00', @in1003, @out1003_ok,     'SUCCESS');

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
SELECT 'repair_orders',             COUNT(*) FROM repair_orders             WHERE id IN (1001, 1002, 1003)
UNION ALL
SELECT 'payments',                  COUNT(*) FROM payments                  WHERE id IN (101, 102, 103)
UNION ALL
SELECT 'member_insurance_policies', COUNT(*) FROM member_insurance_policies WHERE id IN (1, 2, 3, 4, 5)
UNION ALL
SELECT 'insurance_claims',          COUNT(*) FROM insurance_claims          WHERE payment_id IN (101, 102, 103)
UNION ALL
SELECT 'repair_reports',            COUNT(*) FROM repair_reports            WHERE repair_order_id IN (1001, 1002, 1003)
UNION ALL
SELECT 'claim_package_logs',        COUNT(*) FROM claim_package_logs        WHERE repair_order_id IN (1002, 1003)
UNION ALL
SELECT 'settlement_engine_logs',    COUNT(*) FROM settlement_engine_logs    WHERE repair_order_id IN (1001, 1002, 1003);

COMMIT;
