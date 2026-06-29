-- ================================================================
-- CareMate 감사·DLQ·무결성 기능 테스트용 샘플 데이터
--
-- 전제 조건:
--   1. 서버를 한 번 이상 실행해 Hibernate DDL로 테이블이 생성되어야 합니다.
--   2. DataInitializer가 실행되어 admin@test.com 계정이 존재해야 합니다.
--   3. FK 순서를 준수하므로 이 파일을 위에서 아래로 순서대로 실행하세요.
--
-- 테이블 의존 순서:
--   members → repair_shops → repair_orders
--   → payments → insurance_products → member_insurance_policies
--   → insurance_claims → repair_reports → claim_package_logs
--
-- MongoDB 더미 데이터 payment_id(101,102,103) / repair_order_id(1001,1002,1003)
-- 와 일치하도록 PK를 명시합니다.
-- ================================================================

-- ──────────────────────────────────────────────────────────────────
-- 0. 재실행 시 기존 테스트 데이터 정리 (FK 역순)
-- ──────────────────────────────────────────────────────────────────
DELETE FROM claim_package_logs      WHERE repair_order_id IN (1001, 1002, 1003);
DELETE FROM insurance_claims        WHERE payment_id IN (101, 102, 103);
DELETE FROM member_insurance_policies WHERE member_id IN (100, 101, 102);
DELETE FROM repair_reports          WHERE repair_order_id IN (1001, 1002, 1003);
DELETE FROM payments                WHERE id IN (101, 102, 103);
DELETE FROM repair_orders           WHERE id IN (1001, 1002, 1003);
DELETE FROM repair_shops            WHERE id = 10;
DELETE FROM members                 WHERE id IN (100, 101, 102, 103);

-- 관리자 비밀번호 해시 재사용 (DataInitializer: admin@test.com / 1234qwer!)
SET @pw = (SELECT password FROM members WHERE email = 'admin@test.com');

-- ──────────────────────────────────────────────────────────────────
-- 1. 회원 (고객 3명 + 수리점 직원 1명)
-- ──────────────────────────────────────────────────────────────────
INSERT INTO members (id, email, password, name, phone, role, status, provider, social_id, created_at, updated_at)
VALUES
  (100, 'customer1@test.com', @pw, '김민수', '010-1234-5678', 'CUSTOMER',    'ACTIVE', 'local', NULL, NOW(), NOW()),
  (101, 'customer2@test.com', @pw, '이지현', '010-2345-6789', 'CUSTOMER',    'ACTIVE', 'local', NULL, NOW(), NOW()),
  (102, 'customer3@test.com', @pw, '박성훈', '010-3456-7890', 'CUSTOMER',    'ACTIVE', 'local', NULL, NOW(), NOW()),
  (103, 'shop5@test.com',     @pw, '강수리', '010-4567-8901', 'REPAIR_SHOP', 'ACTIVE', 'local', NULL, NOW(), NOW());

-- ──────────────────────────────────────────────────────────────────
-- 2. 수리점
-- ──────────────────────────────────────────────────────────────────
INSERT INTO repair_shops (id, member_id, business_number, shop_name, address, latitude, longitude, phone, status, updated_at)
VALUES
  (10, 103, '123-45-67890', '케어메이트 강남점',
   '서울시 강남구 테헤란로 123', 37.5066, 127.0600, '02-1234-5678', 'ACTIVE', NOW());

-- ──────────────────────────────────────────────────────────────────
-- 3. 수리 주문
--   1001: PAYMENT_COMPLETED → 청구 미완료 (DLQ PENDING 매핑 대상)
--   1002: CLAIM_COMPLETED   → 청구 완료 (DLQ DEAD 매핑 대상)
--   1003: CLAIM_COMPLETED   → 청구 완료 (DLQ RESOLVED 매핑 대상)
-- ──────────────────────────────────────────────────────────────────
INSERT INTO repair_orders
  (id, member_id, repair_shop_id, order_no, damage_description, reserved_visit_at,
   insurance_snapshot, status, rejected_reason, created_at, updated_at)
VALUES
  (1001, 100, 10,
   'ORD-20260629-001',
   '액정 파손으로 터치 완전 불가, 액정에 검은 얼룩 다수',
   '2026-06-15 10:00:00',
   '[{"productId":2,"productName":"하나카드 스마트케어","coveragePerIncident":500000}]',
   'PAYMENT_COMPLETED', NULL,
   '2026-06-14 09:00:00', '2026-06-28 10:00:00'),

  (1002, 101, 10,
   'ORD-20260629-002',
   '배터리 부풀음으로 인한 충전 불가 및 기기 과열',
   '2026-06-20 14:00:00',
   '[{"productId":1,"productName":"KT 폰케어플러스","coveragePerIncident":400000}]',
   'CLAIM_COMPLETED', NULL,
   '2026-06-19 08:00:00', '2026-06-27 09:00:00'),

  (1003, 102, 10,
   'ORD-20260629-003',
   '후면 카메라 렌즈 파손, 사진 촬영 불가',
   '2026-06-25 11:00:00',
   '[{"productId":3,"productName":"삼성화재 휴대폰 보험","coveragePerIncident":600000}]',
   'CLAIM_COMPLETED', NULL,
   '2026-06-24 07:00:00', '2026-06-26 09:30:00');

-- ──────────────────────────────────────────────────────────────────
-- 4. 결제 (payments)
--   무결성 감사 스캔 핵심 대상 — id 101, 102, 103
--   MongoDB payment_integrity_logs의 payment_id와 일치
-- ──────────────────────────────────────────────────────────────────
INSERT INTO payments
  (id, repair_order_id, member_id, total_paid_amount, expected_refund_amount,
   payment_method, pg_receipt_url, paid_at)
VALUES
  (101, 1001, 100, 350000, 280000, 'PG',
   'https://pg.example.com/receipt/r1001', '2026-06-28 09:00:00'),
  (102, 1002, 101, 180000, 150000, 'PG',
   'https://pg.example.com/receipt/r1002', '2026-06-27 08:00:00'),
  (103, 1003, 102, 520000, 420000, 'PG',
   'https://pg.example.com/receipt/r1003', '2026-06-26 07:00:00');

-- ──────────────────────────────────────────────────────────────────
-- 5. 보험 상품 (insurance_products)
--   MongoDB DLQ insurer_info 필드와 provider_name 일치:
--     id=1 KT / id=2 하나카드 / id=3 삼성화재
-- ──────────────────────────────────────────────────────────────────
INSERT INTO insurance_products
  (id, product_name, provider_type, provider_name,
   billing_cycle_months, billing_amount, monthly_fee_equivalent,
   coverage_per_incident, annual_limit, annual_claim_limit,
   self_pay_type, self_pay_amount, self_pay_rate, min_self_pay_amount,
   claim_channel_type, claim_channel_value, summary_note, created_at)
VALUES
  (1, 'KT 폰케어플러스', 'TELECOM', 'KT',
   3, 9900, 3300, 400000, 800000, 2,
   'FIXED', 20000, 0.00, 0,
   'WEBSITE', 'https://kt.com/claim', 'KT 통신사 부가서비스 — 분기 과금', NOW()),

  (2, '하나카드 스마트케어', 'CARD', '하나카드',
   1, 3300, 3300, 500000, 1000000, 2,
   'RATE', 0, 0.10, 30000,
   'KAKAO', '하나카드 청구챗봇', '하나카드 핸드폰 파손 보험 — 자기부담 10%', NOW()),

  (3, '삼성화재 휴대폰 보험', 'CARD', '삼성화재',
   1, 4500, 4500, 600000, 1200000, 2,
   'FIXED', 30000, 0.00, 0,
   'WEBSITE', 'https://samsungfire.com/mobile-claim', '삼성화재 모바일 종합보험', NOW());

-- ──────────────────────────────────────────────────────────────────
-- 6. 회원 보험 가입 내역 (member_insurance_policies)
--   member_id → policy_id → insurer name 해석 체인에 사용됨
--   (AuditService.resolveInsurerInfo 3-hop 조회 경로)
-- ──────────────────────────────────────────────────────────────────
INSERT INTO member_insurance_policies
  (id, member_id, insurance_product_id, provider_type, policy_number, start_date, end_date, annual_claim_count, annual_claimed_amount, status, created_at, updated_at)
VALUES
  (1, 100, 2, 'CARD', 'HC-20260101-0001', '2026-01-01', '2026-12-31', 0,       0, 'ACTIVE', NOW(), NOW()),       -- 김민수 → 하나카드 (미청구)
  (2, 101, 1, 'TELECOM', 'SKT-20260315-0822', '2026-03-15', '2027-03-14', 1, 150000, 'ACTIVE', NOW(), NOW()),        -- 이지현 → KT (1회 청구 완료)
  (3, 102, 3, 'CARD', 'BC-20250501-0999', '2025-05-01', '2026-05-01', 1, 420000, 'EXPIRED', NOW(), NOW());        -- 박성훈 → 삼성화재 (1회 청구 완료)

-- ──────────────────────────────────────────────────────────────────
-- 7. 보험 청구 (insurance_claims)
--   결제 1건당 1개 생성 (보험사 1개 가입 가정)
--   101: CALCULATED   — 아직 패키지 미생성 (PENDING DLQ 대상)
--   102: PACKAGE_READY — 패키지 완료 (DEAD DLQ 대상)
--   103: PACKAGE_READY — 패키지 완료 (RESOLVED DLQ 대상)
-- ──────────────────────────────────────────────────────────────────
INSERT INTO insurance_claims
  (payment_id, member_insurance_policy_id, claim_order,
   base_amount, expected_amount, status, claim_month, created_at)
VALUES
  (101, 1, 1, 350000, 280000, 'CALCULATED',    '2026-06', NOW()),
  (102, 2, 1, 180000, 150000, 'PACKAGE_READY', '2026-06', NOW()),
  (103, 3, 1, 520000, 420000, 'PACKAGE_READY', '2026-06', NOW());

-- ──────────────────────────────────────────────────────────────────
-- 8. 수리 리포트 (repair_reports)
--   ClaimPackageService가 PDF 생성 시 읽는 데이터
--   (order 1001도 삽입 — 실제 청구 API 테스트 시 필요)
-- ──────────────────────────────────────────────────────────────────
INSERT INTO repair_reports
  (repair_order_id, parts_cost, labor_cost, total_repair_cost, trouble_description, created_at)
VALUES
  (1001, 200000, 150000, 350000,
   '액정 파손 및 터치 불가. LCD 모듈과 디지타이저 교체 완료. 외관 스크래치 없음.',
   '2026-06-17 15:00:00'),
  (1002, 100000,  80000, 180000,
   '배터리 부풀음으로 인한 충전 불가 및 과열. 정품 배터리 교체 및 냉각 패드 처리 완료.',
   '2026-06-22 13:00:00'),
  (1003, 320000, 200000, 520000,
   '후면 카메라 렌즈 및 모듈 파손. 카메라 어셈블리 전체 교체 및 AF 캘리브레이션 완료.',
   '2026-06-26 10:00:00');

-- ──────────────────────────────────────────────────────────────────
-- 9. 청구 패키지 로그 (claim_package_logs)
--   멱등 가드: CLAIM_COMPLETED 상태 주문만 존재해야 함
--   order 1001(PAYMENT_COMPLETED)은 의도적으로 제외 — 재청구 테스트 가능
-- ──────────────────────────────────────────────────────────────────
INSERT INTO claim_package_logs (repair_order_id, created_at)
VALUES
  (1002, '2026-06-27 09:00:00'),
  (1003, '2026-06-26 09:30:00');

-- ──────────────────────────────────────────────────────────────────
-- 확인 쿼리
-- ──────────────────────────────────────────────────────────────────
SELECT '=== 삽입 결과 확인 ===' AS '';

SELECT 'members'                  AS 테이블, COUNT(*) AS 건수 FROM members                  WHERE id BETWEEN 100 AND 103
UNION ALL
SELECT 'repair_shops',            COUNT(*) FROM repair_shops            WHERE id = 10
UNION ALL
SELECT 'repair_orders',           COUNT(*) FROM repair_orders           WHERE id IN (1001,1002,1003)
UNION ALL
SELECT 'payments',                COUNT(*) FROM payments                WHERE id IN (101,102,103)
UNION ALL
SELECT 'insurance_products',      COUNT(*) FROM insurance_products      WHERE id IN (1,2,3)
UNION ALL
SELECT 'member_insurance_policies', COUNT(*) FROM member_insurance_policies WHERE id IN (1,2,3)
UNION ALL
SELECT 'insurance_claims',        COUNT(*) FROM insurance_claims        WHERE payment_id IN (101,102,103)
UNION ALL
SELECT 'repair_reports',          COUNT(*) FROM repair_reports          WHERE repair_order_id IN (1001,1002,1003)
UNION ALL
SELECT 'claim_package_logs',      COUNT(*) FROM claim_package_logs      WHERE repair_order_id IN (1002,1003);

-- 결제-보험 연결 체인 확인 (AuditService.resolveInsurerInfo 경로)
SELECT '=== 결제-보험사 연결 체인 ===' AS '';
SELECT
  p.id                      AS payment_id,
  p.total_paid_amount        AS 결제금액,
  mip.id                    AS policy_id,
  ip.provider_name           AS 보험사,
  ic.expected_amount         AS 예상환급액,
  ic.status                  AS 청구상태
FROM payments p
JOIN insurance_claims ic          ON ic.payment_id = p.id
JOIN member_insurance_policies mip ON mip.id = ic.member_insurance_policy_id
JOIN insurance_products ip        ON ip.id = mip.insurance_product_id
WHERE p.id IN (101, 102, 103)
ORDER BY p.id;
commit;