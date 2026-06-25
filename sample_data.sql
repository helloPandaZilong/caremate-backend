-- =============================================================
-- CareMate 샘플 데이터 — 팀 테스트용
-- 실행 순서: members → repair_shops → repair_orders
-- =============================================================

USE caremate;

-- ─────────────────────────────────────────────
-- 1. 테스트 회원 (비밀번호: test1234)
--    BCrypt: $2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lh3y
-- ─────────────────────────────────────────────
INSERT IGNORE INTO members (email, password, name, phone, role, status, created_at, updated_at) VALUES
  -- 고객 계정
  ('customer1@test.com', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lh3y', '김민준', '010-1111-2222', 'CUSTOMER',     'ACTIVE', NOW(), NOW()),
  ('customer2@test.com', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lh3y', '이수연', '010-2222-3333', 'CUSTOMER',     'ACTIVE', NOW(), NOW()),
  ('customer3@test.com', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lh3y', '박도현', '010-3333-4444', 'CUSTOMER',     'ACTIVE', NOW(), NOW()),
  -- 수리점 계정
  ('shop1@test.com',     '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lh3y', '강남센터 원장', '010-9999-0000', 'REPAIR_SHOP', 'ACTIVE', NOW(), NOW());

-- ─────────────────────────────────────────────
-- 2. 테스트 수리점
-- ─────────────────────────────────────────────
INSERT IGNORE INTO repair_shops (member_id, business_number, shop_name, address, latitude, longitude, phone, status, updated_at)
VALUES (
  (SELECT id FROM members WHERE email = 'shop1@test.com'),
  '123-45-67890',
  '강남 스마트케어',
  '서울특별시 강남구 테헤란로 152',
  37.5000870,
  127.0359900,
  '02-1234-5678',
  'ACTIVE',
  NOW()
);

-- ─────────────────────────────────────────────
-- 3. 테스트 repair_orders — 모든 상태 커버
-- ─────────────────────────────────────────────
INSERT INTO repair_orders
  (member_id, repair_shop_id, order_no, damage_description, reserved_visit_at, insurance_snapshot, status, rejected_reason, created_at, updated_at)
VALUES

-- RECEIVED (접수 대기)
(
  (SELECT id FROM members WHERE email = 'customer1@test.com'),
  (SELECT id FROM repair_shops WHERE business_number = '123-45-67890'),
  'CM-2026-TEST-001',
  'iPhone 15 Pro 액정 파손 및 터치 불량',
  '2026-06-27 10:00:00',
  '{"provider": "KT", "productName": "KT 365 폰케어", "coveragePerIncident": 800000}',
  'RECEIVED', NULL, NOW(), NOW()
),
(
  (SELECT id FROM members WHERE email = 'customer2@test.com'),
  (SELECT id FROM repair_shops WHERE business_number = '123-45-67890'),
  'CM-2026-TEST-002',
  'Galaxy S24 배터리 급격한 방전 및 과열',
  '2026-06-27 14:00:00',
  '{"provider": "SK텔레콤", "productName": "T 올케어플러스6", "coveragePerIncident": 700000}',
  'RECEIVED', NULL, NOW(), NOW()
),

-- ACCEPTED (수리 확정)
(
  (SELECT id FROM members WHERE email = 'customer3@test.com'),
  (SELECT id FROM repair_shops WHERE business_number = '123-45-67890'),
  'CM-2026-TEST-003',
  'iPhone 14 카메라 렌즈 파손',
  '2026-06-28 11:00:00',
  '{"provider": "하나카드", "productName": "휴대폰케어", "coveragePerIncident": 100000}',
  'ACCEPTED', NULL, NOW(), NOW()
),
(
  (SELECT id FROM members WHERE email = 'customer1@test.com'),
  (SELECT id FROM repair_shops WHERE business_number = '123-45-67890'),
  'CM-2026-TEST-004',
  'Galaxy Z Flip 5 힌지 파손으로 폴딩 불가',
  '2026-06-28 15:00:00',
  '{}',
  'ACCEPTED', NULL, NOW(), NOW()
),

-- REJECTED (반려)
(
  (SELECT id FROM members WHERE email = 'customer2@test.com'),
  (SELECT id FROM repair_shops WHERE business_number = '123-45-67890'),
  'CM-2026-TEST-005',
  'Pixel 8 Pro 침수 후 전원 불량',
  '2026-06-25 11:00:00',
  '{}',
  'REJECTED', '해당 일시 예약이 마감되었습니다. 다른 날짜로 다시 신청해 주세요.', NOW(), NOW()
),

-- NO_SHOW (노쇼)
(
  (SELECT id FROM members WHERE email = 'customer3@test.com'),
  (SELECT id FROM repair_shops WHERE business_number = '123-45-67890'),
  'CM-2026-TEST-006',
  'iPhone 13 스피커 음량 저하 및 통화 불량',
  '2026-06-24 10:00:00',
  '{"provider": "KB국민카드", "productName": "폰케어서비스", "coveragePerIncident": 100000}',
  'NO_SHOW', NULL, NOW(), NOW()
),

-- IN_REPAIR (수리 중)
(
  (SELECT id FROM members WHERE email = 'customer1@test.com'),
  (SELECT id FROM repair_shops WHERE business_number = '123-45-67890'),
  'CM-2026-TEST-007',
  'Galaxy S23 충전 포트 불량 및 간헐적 충전 불가',
  '2026-06-26 13:00:00',
  '{"provider": "KT", "productName": "KT 365 폰케어", "coveragePerIncident": 800000}',
  'IN_REPAIR', NULL, NOW(), NOW()
),

-- REPAIR_DONE (수리 완료)
(
  (SELECT id FROM members WHERE email = 'customer2@test.com'),
  (SELECT id FROM repair_shops WHERE business_number = '123-45-67890'),
  'CM-2026-TEST-008',
  'iPhone 12 후면 유리 파손',
  '2026-06-20 09:00:00',
  '{"provider": "현대카드", "productName": "폰케어팩", "coveragePerIncident": 100000}',
  'REPAIR_DONE', NULL, NOW(), NOW()
);

-- 확인
SELECT
  ro.order_no,
  m.name   AS customer_name,
  m.email  AS customer_email,
  rs.shop_name,
  ro.status,
  ro.reserved_visit_at
FROM repair_orders ro
JOIN members      m  ON ro.member_id     = m.id
JOIN repair_shops rs ON ro.repair_shop_id = rs.id
ORDER BY ro.created_at;
