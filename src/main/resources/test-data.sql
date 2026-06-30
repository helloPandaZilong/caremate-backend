-- ============================================================
-- 비대면 AS 접수 테스트 데이터
-- 비밀번호: 1234qwer! (BCrypt)
-- 실행 순서: members → repair_shops → shop_operating_hours → insurance_products
-- ============================================================

-- ──────────────────────────────────────────
-- 1. 서비스센터 회원 (REPAIR_SHOP / ACTIVE)
-- ──────────────────────────────────────────
INSERT INTO members (email, password, name, phone, role, status, created_at, updated_at) VALUES
  ('shop-samsung@caremate.com', '$2b$10$OSgA2Io8gPClzqVBm1loX.lUdXh/XIFe/4eOZDvCBCOe8Eb39Wlzi', '삼성전자 강남점', '02-1234-5678', 'REPAIR_SHOP', 'ACTIVE', NOW(), NOW()),
  ('shop-lg@caremate.com',      '$2b$10$OSgA2Io8gPClzqVBm1loX.lUdXh/XIFe/4eOZDvCBCOe8Eb39Wlzi', 'LG전자 홍대점',   '02-2345-6789', 'REPAIR_SHOP', 'ACTIVE', NOW(), NOW()),
  ('shop-apple@caremate.com',   '$2b$10$OSgA2Io8gPClzqVBm1loX.lUdXh/XIFe/4eOZDvCBCOe8Eb39Wlzi', '애플 명동점',     '02-3456-7890', 'REPAIR_SHOP', 'ACTIVE', NOW(), NOW());

-- ──────────────────────────────────────────
-- 2. repair_shops
-- ──────────────────────────────────────────
INSERT INTO repair_shops (member_id, business_number, shop_name, address, latitude, longitude, phone, status, updated_at)
SELECT id, '123-45-67890', '삼성전자 서비스센터 강남점', '서울특별시 강남구 테헤란로 212', 37.5052, 127.0535, '02-1234-5678', 'ACTIVE', NOW()
FROM members WHERE email = 'shop-samsung@caremate.com';

INSERT INTO repair_shops (member_id, business_number, shop_name, address, latitude, longitude, phone, status, updated_at)
SELECT id, '234-56-78901', 'LG전자 서비스센터 홍대점', '서울특별시 마포구 양화로 176', 37.5567, 126.9229, '02-2345-6789', 'ACTIVE', NOW()
FROM members WHERE email = 'shop-lg@caremate.com';

INSERT INTO repair_shops (member_id, business_number, shop_name, address, latitude, longitude, phone, status, updated_at)
SELECT id, '345-67-89012', '애플 공인 서비스센터 명동점', '서울특별시 중구 명동길 74', 37.5604, 126.9824, '02-3456-7890', 'ACTIVE', NOW()
FROM members WHERE email = 'shop-apple@caremate.com';

-- ──────────────────────────────────────────
-- 3. 운영시간 (월~금 09:00-18:00 / 토 09:00-13:00 / 일 휴무)
--    day_of_week: 0=일, 1=월, 2=화, 3=수, 4=목, 5=금, 6=토
-- ──────────────────────────────────────────
INSERT INTO shop_operating_hours (repair_shop_id, day_of_week, open_time, close_time, is_closed)
SELECT rs.id, days.day,
  CASE days.day WHEN 0 THEN NULL WHEN 6 THEN '09:00:00' ELSE '09:00:00' END,
  CASE days.day WHEN 0 THEN NULL WHEN 6 THEN '13:00:00' ELSE '18:00:00' END,
  CASE days.day WHEN 0 THEN TRUE  ELSE FALSE END
FROM repair_shops rs
JOIN (
  SELECT 0 AS day UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL
  SELECT 3         UNION ALL SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6
) days
WHERE rs.business_number IN ('123-45-67890', '234-56-78901', '345-67-89012');

-- ──────────────────────────────────────────
-- 4. 보험 상품
-- ──────────────────────────────────────────
INSERT INTO insurance_products
  (product_name, provider_type, provider_name,
   billing_cycle_months, billing_amount, monthly_fee_equivalent,
   coverage_per_incident, annual_limit, annual_claim_limit,
   self_pay_type, self_pay_amount, self_pay_rate, min_self_pay_amount,
   claim_channel_type, claim_channel_value, summary_note, created_at)
VALUES
  -- TELECOM
  ('KT 핸드폰 파손보험',      'TELECOM', 'KT',   1, 5900, 5900, 300000,  600000, 2,
   'FIXED', 30000, 0.00, 0,     'WEBSITE', 'https://shop.kt.com/claim',          '월 5,900원 / 사고당 최대 30만원 보장', NOW()),

  ('SKT T보험 프리미엄',      'TELECOM', 'SKT',  1, 7700, 7700, 500000, 1000000, 2,
   'RATE',      0, 0.20, 30000, 'WEBSITE', 'https://www.tworld.co.kr/insurance', '월 7,700원 / 자기부담 20% (최소 3만원)', NOW()),

  ('LGU+ 폰케어 플러스',      'TELECOM', 'LGU+', 1, 4900, 4900, 200000,  400000, 2,
   'FIXED', 20000, 0.00, 0,     'KAKAO',   'https://www.lguplus.com/phoncare',   '월 4,900원 / 사고당 최대 20만원 보장', NOW()),

  -- CARD
  ('삼성카드 스마트폰 보험',   'CARD', '삼성카드',  1,  3300, 3300, 300000,  600000, 2,
   'FIXED', 30000, 0.00, 0,     'WEBSITE', 'https://www.samsungcard.com/insurance', '월 3,300원 / 삼성카드 결제 단말 전용', NOW()),

  ('현대카드 폰 안심보험',     'CARD', '현대카드',  3,  9900, 3300, 300000,  600000, 2,
   'RATE',      0, 0.15, 20000, 'KAKAO',   'https://www.hyundaicard.com/insurance',  '3개월 9,900원 / 자기부담 15% (최소 2만원)', NOW());

-- ──────────────────────────────────────────
-- 5. 테스트 고객 + 보험 가입 (선택)
--    customer@caremate.com / 1234qwer!
-- ──────────────────────────────────────────
INSERT INTO members (email, password, name, phone, role, status, created_at, updated_at) VALUES
  ('customer@caremate.com', '$2b$10$OSgA2Io8gPClzqVBm1loX.lUdXh/XIFe/4eOZDvCBCOe8Eb39Wlzi', '홍길동', '010-1234-5678', 'CUSTOMER', 'ACTIVE', NOW(), NOW());

-- KT 보험 가입 (고객 → TELECOM ACTIVE)
INSERT INTO member_insurance_policies
  (member_id, insurance_product_id, provider_type, policy_number, start_date, end_date,
   annual_claim_count, annual_claimed_amount, status, created_at, updated_at)
SELECT
  m.id,
  p.id,
  'TELECOM',
  'KT-TEST-20260101',
  '2026-01-01',
  '2026-12-31',
  0, 0, 'ACTIVE',
  NOW(), NOW()
FROM members m, insurance_products p
WHERE m.email = 'customer@caremate.com'
  AND p.product_name = 'KT 핸드폰 파손보험';
