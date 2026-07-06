-- =============================================================
-- CareMate — 스마트폰 A/S 보험 통합 관리 플랫폼
-- ERD 기준 통합본 v2.4 / MySQL DDL
-- =============================================================

-- ==========================================
-- 0. 기존 데이터베이스 초기화 및 생성
-- ==========================================
DROP DATABASE caremate;
CREATE DATABASE caremate DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE caremate;
SET FOREIGN_KEY_CHECKS = 0;

-- -------------------------------------------------------------
-- 4.1 members
-- -------------------------------------------------------------
CREATE TABLE members (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    email      VARCHAR(100) NOT NULL,
    password   VARCHAR(255) NOT NULL,
    name       VARCHAR(50)  NOT NULL,
    phone      VARCHAR(20)  NOT NULL,
    role       VARCHAR(20)  NOT NULL COMMENT 'CUSTOMER / REPAIR_SHOP / ADMIN',
    status     VARCHAR(20)  NOT NULL COMMENT 'ACTIVE / INACTIVE',
    provider     VARCHAR(20) DEFAULT 'LOCAL' COMMENT 'LOCAL / GOOGLE',
    social_id    VARCHAR(255),               -- 추가됨
    created_at DATETIME     NOT NULL,
    updated_at DATETIME     NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_members_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='회원 계정';

-- -------------------------------------------------------------
-- 4.2 repair_shops
-- -------------------------------------------------------------
CREATE TABLE repair_shops (
    id              BIGINT         NOT NULL AUTO_INCREMENT,
    member_id       BIGINT         NOT NULL,
    business_number VARCHAR(20)    NOT NULL,
    shop_name       VARCHAR(100)   NOT NULL,
    address         VARCHAR(255)   NOT NULL,
    latitude        DECIMAL(10, 7) NOT NULL,
    longitude       DECIMAL(10, 7) NOT NULL,
    phone           VARCHAR(20)    NOT NULL,
    status          VARCHAR(20)    NOT NULL COMMENT 'ACTIVE / INACTIVE',
    fee_rate        INT            NOT NULL DEFAULT 10 COMMENT '플랫폼 수수료율(%)',
    avg_rating      DECIMAL(3, 2)  NOT NULL DEFAULT 0 COMMENT '평균 별점 캐시',
    review_count    INT            NOT NULL DEFAULT 0 COMMENT '별점 개수 캐시',
    brands          VARCHAR(50)    NULL COMMENT '취급 브랜드 콤마 구분 (예: Apple,Samsung)',
    updated_at      DATETIME       NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_repair_shops_business_number (business_number),
    CONSTRAINT fk_repair_shops_member FOREIGN KEY (member_id) REFERENCES members (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='공식 서비스센터';

-- -------------------------------------------------------------
-- 4.3 shop_operating_hours
-- -------------------------------------------------------------
CREATE TABLE shop_operating_hours (
    id              BIGINT  NOT NULL AUTO_INCREMENT,
    repair_shop_id  BIGINT  NOT NULL,
    day_of_week     TINYINT NOT NULL COMMENT '0=일 ~ 6=토',
    open_time       TIME    NULL,
    close_time      TIME    NULL,
    is_closed       BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    UNIQUE KEY uq_shop_operating_hours (repair_shop_id, day_of_week),
    CONSTRAINT fk_shop_operating_hours_shop FOREIGN KEY (repair_shop_id) REFERENCES repair_shops (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='수리점 요일별 운영시간';

-- -------------------------------------------------------------
-- 4.4 insurance_products
-- -------------------------------------------------------------
CREATE TABLE insurance_products (
    id                      BIGINT        NOT NULL AUTO_INCREMENT,
    product_name            VARCHAR(100)  NOT NULL,
    provider_type           VARCHAR(20)   NOT NULL COMMENT 'TELECOM / CARD',
    provider_name           VARCHAR(100)  NOT NULL,
    billing_cycle_months    INT           NOT NULL DEFAULT 1,
    billing_amount          INT           NOT NULL,
    monthly_fee_equivalent  INT           NOT NULL COMMENT '월 환산 이용료 (UI 비교용)',
    coverage_per_incident   INT           NOT NULL,
    annual_limit            INT           NOT NULL,
    annual_claim_limit      INT           NOT NULL,
    self_pay_type           VARCHAR(20)   NOT NULL COMMENT 'FIXED / RATE',
    self_pay_amount         INT           NOT NULL DEFAULT 0,
    self_pay_rate           DECIMAL(5, 2) NOT NULL DEFAULT 0.00,
    min_self_pay_amount     INT           NOT NULL DEFAULT 0,
    claim_channel_type      VARCHAR(20)   NOT NULL COMMENT 'WEBSITE / KAKAO',
    claim_channel_value     VARCHAR(255)  NOT NULL,
    summary_note            VARCHAR(255)  NULL,
    created_at              DATETIME      NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='보험 상품 마스터';

-- -------------------------------------------------------------
-- 4.5 member_insurance_policies
-- -------------------------------------------------------------
CREATE TABLE member_insurance_policies (
    id                     BIGINT       NOT NULL AUTO_INCREMENT,
    member_id              BIGINT       NOT NULL,
    insurance_product_id   BIGINT       NOT NULL,
    provider_type          VARCHAR(20)  NOT NULL COMMENT 'TELECOM / CARD (가입 시 복사)',
    policy_number          VARCHAR(100) NOT NULL,
    start_date             DATE         NOT NULL,
    end_date               DATE         NOT NULL,
    annual_claim_count     INT          NOT NULL DEFAULT 0,
    annual_claimed_amount  INT          NOT NULL DEFAULT 0,
    status                 VARCHAR(20)  NOT NULL COMMENT 'ACTIVE / EXPIRED / DELETED',
    created_at             DATETIME     NOT NULL,
    updated_at             DATETIME     NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_mip_member  FOREIGN KEY (member_id)            REFERENCES members (id),
    CONSTRAINT fk_mip_product FOREIGN KEY (insurance_product_id) REFERENCES insurance_products (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='고객별 가입 보험 계약';

-- 동일 provider_type ACTIVE는 1건만 허용 (애플리케이션 레벨 보장 + 인덱스 참고용)
CREATE UNIQUE INDEX uq_mip_active_provider
    ON member_insurance_policies (member_id, provider_type, status);

-- -------------------------------------------------------------
-- 4.6 repair_orders
-- -------------------------------------------------------------
CREATE TABLE repair_orders (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    member_id           BIGINT       NOT NULL,
    repair_shop_id      BIGINT       NOT NULL,
    order_no            VARCHAR(50)  NOT NULL,
    damage_description  TEXT         NOT NULL,
    reserved_visit_at   DATETIME     NOT NULL,
    insurance_snapshot  JSON         NOT NULL COMMENT '접수 시점 보험 약관 동결',
    status              VARCHAR(30)  NOT NULL COMMENT '9종 enum 참조',
    rejected_reason     TEXT         NULL,
    created_at          DATETIME     NOT NULL,
    updated_at          DATETIME     NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_repair_orders_order_no (order_no),
    CONSTRAINT fk_repair_orders_member FOREIGN KEY (member_id)      REFERENCES members (id),
    CONSTRAINT fk_repair_orders_shop   FOREIGN KEY (repair_shop_id) REFERENCES repair_shops (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='A/S 접수 원본 및 워크플로우';

-- -------------------------------------------------------------
-- 4.7 order_images
-- -------------------------------------------------------------
CREATE TABLE order_images (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    repair_order_id  BIGINT       NOT NULL,
    image_type       VARCHAR(20)  NOT NULL COMMENT 'BEFORE_REPAIR / AFTER_REPAIR',
    image_url        VARCHAR(500) NOT NULL,
    created_at       DATETIME     NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_order_images_order FOREIGN KEY (repair_order_id) REFERENCES repair_orders (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='접수/완료 시점 첨부 사진';

-- -------------------------------------------------------------
-- 4.8 order_status_histories  (INSERT ONLY)
-- -------------------------------------------------------------
CREATE TABLE order_status_histories (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    repair_order_id  BIGINT       NOT NULL,
    previous_status  VARCHAR(30)  NOT NULL,
    changed_status   VARCHAR(30)  NOT NULL,
    changed_by       BIGINT       NULL COMMENT 'NULL = 시스템',
    note             TEXT         NULL,
    changed_at       DATETIME     NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_osh_order  FOREIGN KEY (repair_order_id) REFERENCES repair_orders (id),
    CONSTRAINT fk_osh_member FOREIGN KEY (changed_by)      REFERENCES members (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='상태 변경 이력 (INSERT ONLY)';

-- -------------------------------------------------------------
-- 4.9 repair_reports  (repair_orders 1:1)
-- -------------------------------------------------------------
CREATE TABLE repair_reports (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    repair_order_id     BIGINT       NOT NULL,
    trouble_description TEXT         NOT NULL,
    repair_rows         JSON         NULL     COMMENT '수리 항목 상세 [{item,part,qty,unitPrice}]',
    parts_cost          INT          NOT NULL,
    labor_cost          INT          NOT NULL,
    total_repair_cost   INT          NOT NULL COMMENT 'parts_cost + labor_cost',
    repair_result       VARCHAR(20)  NOT NULL DEFAULT 'success' COMMENT 'success / partial / fail',
    warranty            VARCHAR(20)  NOT NULL DEFAULT '3개월',
    remarks             TEXT         NULL,
    created_at          DATETIME     NOT NULL,
    updated_at          DATETIME     NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_repair_reports_order (repair_order_id),
    CONSTRAINT fk_repair_reports_order FOREIGN KEY (repair_order_id) REFERENCES repair_orders (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='정형 수리 리포트';

-- -------------------------------------------------------------
-- 4.10 payments  (repair_orders 1:1)
-- -------------------------------------------------------------
CREATE TABLE payments (
    id                      BIGINT       NOT NULL AUTO_INCREMENT,
    repair_order_id         BIGINT       NOT NULL,
    member_id               BIGINT       NOT NULL,
    total_paid_amount       INT          NOT NULL,
    expected_refund_amount  INT          NOT NULL DEFAULT 0,
    payment_method          VARCHAR(20)  NOT NULL DEFAULT 'PG',
    pg_receipt_url          VARCHAR(255) NOT NULL,
    payment_key             VARCHAR(200) NULL,
    paid_at                 DATETIME     NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_payments_order (repair_order_id),
    CONSTRAINT fk_payments_order  FOREIGN KEY (repair_order_id) REFERENCES repair_orders (id),
    CONSTRAINT fk_payments_member FOREIGN KEY (member_id)       REFERENCES members (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='인앱 PG 결제 및 영수증';

-- -------------------------------------------------------------
-- 4.10-1 shop_reviews  (repair_orders 1:1)
-- -------------------------------------------------------------
CREATE TABLE shop_reviews (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    repair_order_id   BIGINT       NOT NULL,
    member_id         BIGINT       NOT NULL COMMENT '작성자(고객)',
    repair_shop_id    BIGINT       NOT NULL,
    rating            TINYINT      NOT NULL COMMENT '1~5 정수 별점',
    created_at        DATETIME     NOT NULL,
    updated_at        DATETIME     NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_shop_reviews_order (repair_order_id),
    CONSTRAINT fk_shop_reviews_order   FOREIGN KEY (repair_order_id) REFERENCES repair_orders (id),
    CONSTRAINT fk_shop_reviews_member  FOREIGN KEY (member_id)       REFERENCES members (id),
    CONSTRAINT fk_shop_reviews_shop    FOREIGN KEY (repair_shop_id)  REFERENCES repair_shops (id),
    CONSTRAINT chk_shop_reviews_rating CHECK (rating BETWEEN 1 AND 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='수리점 별점';

-- -------------------------------------------------------------
-- 4.11 insurance_claims
-- -------------------------------------------------------------
CREATE TABLE insurance_claims (
    id                          BIGINT       NOT NULL AUTO_INCREMENT,
    payment_id                  BIGINT       NOT NULL,
    member_insurance_policy_id  BIGINT       NOT NULL,
    claim_order                 INT          NOT NULL COMMENT '1=통신사, 2=카드사',
    base_amount                 INT          NOT NULL,
    expected_amount             INT          NOT NULL,
    status                      VARCHAR(20)  NOT NULL COMMENT 'CALCULATED / PACKAGE_READY / SETTLED',
    claim_month                 VARCHAR(7)   NOT NULL COMMENT 'YYYY-MM',
    created_at                  DATETIME     NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_ic_payment FOREIGN KEY (payment_id)                 REFERENCES payments (id),
    CONSTRAINT fk_ic_policy  FOREIGN KEY (member_insurance_policy_id) REFERENCES member_insurance_policies (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='보험사별 분할 청구 건';

-- -------------------------------------------------------------
-- 4.12 claim_package_logs  (repair_orders 1:1)
-- -------------------------------------------------------------
CREATE TABLE claim_package_logs (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    repair_order_id BIGINT       NOT NULL,
    created_at      DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_repair_order_id (repair_order_id),
    CONSTRAINT fk_claim_package_log_order FOREIGN KEY (repair_order_id) REFERENCES repair_orders (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='청구 패키지 생성 로그';

-- -------------------------------------------------------------
-- 4.13 settlement_engine_logs
-- -------------------------------------------------------------
CREATE TABLE settlement_engine_logs (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    repair_order_id  BIGINT       NOT NULL,
    executed_at      DATETIME     NOT NULL,
    input_snapshot   TEXT         NOT NULL COMMENT 'JSON',
    output_snapshot  TEXT         NOT NULL COMMENT 'JSON',
    status           VARCHAR(20)  NOT NULL COMMENT 'SUCCESS / FAILED',
    PRIMARY KEY (id),
    CONSTRAINT fk_sel_order FOREIGN KEY (repair_order_id) REFERENCES repair_orders (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='정산 엔진 실행 로그';

-- -------------------------------------------------------------
-- 4.14 monthly_settlements
-- -------------------------------------------------------------
CREATE TABLE monthly_settlements (
    id                           BIGINT      NOT NULL AUTO_INCREMENT,
    repair_shop_id               BIGINT      NOT NULL,
    settlement_month             VARCHAR(7)  NOT NULL COMMENT 'YYYY-MM',
    total_payment_amount         BIGINT      NOT NULL,
    order_count                  INT         NOT NULL,
    total_expected_refund_amount BIGINT      NOT NULL,
    billing_status               VARCHAR(20) NOT NULL COMMENT 'PENDING, NOTIFIED, PAID, OVERDUE',
    due_date                     VARCHAR(10) NULL COMMENT '납부 기한',
    due_reminded_at              DATETIME    NULL COMMENT '납부 마감 하루 전 알림 발송 시각',
    notified_at                  DATETIME    NULL COMMENT '알림 시작',
    created_at                   DATETIME    NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_monthly_settlements (repair_shop_id, settlement_month),
    CONSTRAINT fk_ms_shop FOREIGN KEY (repair_shop_id) REFERENCES repair_shops (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='수리점 월간 매출 집계';

-- -------------------------------------------------------------
-- 4.15 batch_execution_logs
-- -------------------------------------------------------------
CREATE TABLE batch_execution_logs (
    id                 BIGINT       NOT NULL AUTO_INCREMENT,
    settlement_month   VARCHAR(7)   NOT NULL COMMENT 'YYYY-MM',
    executed_at        DATETIME     NOT NULL,
    target_shop_count  INT          NOT NULL,
    success_count      INT          NOT NULL,
    fail_count         INT          NOT NULL,
    total_amount       BIGINT       NOT NULL,
    status             VARCHAR(20)  NOT NULL COMMENT 'SUCCESS / PARTIAL_FAIL / FAILED',
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='월말 배치 실행 이력';

-- -------------------------------------------------------------
-- 4.16 notifications
-- -------------------------------------------------------------
CREATE TABLE notifications (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    member_id        BIGINT       NOT NULL,
    repair_order_id  BIGINT       NULL COMMENT '배치 알림 등 무관 건은 NULL',
    type             VARCHAR(50)  NOT NULL,
    message          TEXT         NOT NULL,
    is_read          BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at       DATETIME     NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_notif_member FOREIGN KEY (member_id)       REFERENCES members (id),
    CONSTRAINT fk_notif_order  FOREIGN KEY (repair_order_id) REFERENCES repair_orders (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='상태 변경 인앱 알림';

-- -------------------------------------------------------------
-- 4.17 guide_confirmations
-- -------------------------------------------------------------
CREATE TABLE guide_confirmations (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    member_id     BIGINT       NOT NULL,
    guide_type    VARCHAR(30)  NOT NULL COMMENT 'REPAIR_REPORT_GUIDE / PLATFORM_PROCESS_GUIDE',
    score         INT          NOT NULL COMMENT '퀴즈 정답률(%) — 80 이상만 INSERT',
    confirmed_at  DATETIME     NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_guide_confirmations (member_id, guide_type),
    CONSTRAINT fk_gc_member FOREIGN KEY (member_id) REFERENCES members (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='수리점 직원 LMS 교육 확인';

SET FOREIGN_KEY_CHECKS = 1;

-- =============================================================
-- 시드 데이터 — 보험 상품 (insurance_products)
-- =============================================================
INSERT INTO insurance_products
(product_name, provider_type, provider_name,
 billing_cycle_months, billing_amount, monthly_fee_equivalent,
 coverage_per_incident, annual_limit, annual_claim_limit,
 self_pay_type, self_pay_amount, self_pay_rate, min_self_pay_amount,
 claim_channel_type, claim_channel_value, summary_note, created_at)
VALUES
-- KT 365 폰케어 파손형 (SAMSUNG , 자기부담금 25%, 최소 3만원, 최대 80만원)
('KT 365 폰케어(파손형)', 'TELECOM', 'KT',
 1, 5900, 5900,
 800000, 800000, 3,
 'RATE', 0, 25.00, 30000,
 'WEBSITE', 'https://www.ktphoneins.com/submit/broken/guide', 'KT 고객 전용 파손 보험', NOW()),

-- KT 365 폰케어 일반형 (SAMSUNG, 자기부담금 25%, 최소 3만원, 최대 70만원)
('KT 365 폰케어(일반형)', 'TELECOM', 'KT',
 1, 6500, 6500,
 800000, 800000, 3,
 'RATE', 0, 25.00, 30000,
 'WEBSITE', 'https://www.ktphoneins.com/submit/broken/guide', 'KT 고객 전용 일반 보험', NOW()),

-- SKT 파손형 (SAMSUNG, 자기부담금 25%, 최소 3만원, 최대 80만원)
('T 올케어플러스6(파손형)', 'TELECOM', 'SKT',
 1, 6500, 6500,
 800000, 800000, 3,
 'RATE', 0, 25.00, 30000,
 'WEBSITE', 'https://www.tallcare.co.kr/#/claim/rr', 'SKT 고객 전용 보험', NOW()),

-- LG U+ 파손 일반형 (SAMSUNG, 자기부담금 25%, 최소 3만원, 최대 40만원)
('LG U+ 폰 안심패스(파손 일반형)', 'TELECOM', 'LG U+',
 1, 4900, 4900,
 400000, 400000, 3,
 'RATE', 0, 25.00, 30000,
 'WEBSITE', 'https://www.lgucareplus.co.kr/#/apply/broken', 'LG U+ 고객 전용 보험', NOW()),

-- LG U+ 파손 고급형 (SAMSUNG, 자기부담금 25%, 최소 3만원, 최대 80만원)
('LG U+ 폰 안심패스(파손 고급형)', 'TELECOM', 'LG U+',
 1, 6200, 6200,
 800000, 800000, 3,
 'RATE', 0, 25.00, 30000,
 'WEBSITE', 'https://www.lgucareplus.co.kr/#/apply/broken', 'LG U+ 고객 전용 보험', NOW()),

-- 현대카드 폰케어팩 (SAMSUNG, 자기부담금 3만원 정액, 최대 7만원)
('현대카드 폰케어팩', 'CARD', '현대카드',
 6, 5000, 834,
 100000, 100000, 2,
 'FIXED', 30000, 0.00, 0,
 'KAKAO', 'https://pf.kakao.com/_rxepcj', '6개월 결제, 현대카드 전용', NOW()),

-- 하나카드 휴대폰케어 (SAMSUNG, 자기부담금 3만원 정액, 최대 7만원)
('하나카드 휴대폰케어', 'CARD', '하나카드',
 1, 1800, 1800,
 100000, 100000, 2,
 'FIXED', 30000, 0.00, 0,
 'KAKAO', 'https://pf.kakao.com/_rxepcj', '하나카드 전용 월 1,800원', NOW()),

-- 삼성카드 안심쇼핑플러스 (SAMSUNG, 자기부담금 3만원 정액, 최대 7만원)
('삼성카드 안심쇼핑플러스', 'CARD', '삼성카드',
 1, 8500, 8500,
 100000, 100000, 2,
 'FIXED', 30000, 0.00, 0,
 'KAKAO', 'https://pf.kakao.com/_rxepcj', '삼성카드 전용 월 8,500원', NOW()),

-- 우리카드 폰케어팩서비스 (SAMSUNG, 자기부담금 3만원 정액, 최대 7만원)
('우리카드 폰케어팩서비스', 'CARD', '우리카드',
 1, 990, 990,
 100000, 100000, 2,
 'FIXED', 30000, 0.00, 0,
 'KAKAO', 'https://pf.kakao.com/_xdPHxmb', '우리카드 전용 월 9,90원', NOW()),

-- 롯데카드
('롯데카드 휴대폰케어', 'CARD', '롯데카드',
 1, 1800, 1800,
 100000, 100000, 2,
 'FIXED', 30000, 0.00, 0,
 'KAKAO', 'https://pf.kakao.com/_fxlzNG', '롯데카드 전용 월 1,800원', NOW()),

-- KB국민카드
('KB국민카드 폰케어서비스', 'CARD', 'KB국민카드',
 1, 990, 990,
 100000, 100000, 2,
 'FIXED', 30000, 0.00, 0,
 'KAKAO', 'https://pf.kakao.com/_mExdTn', 'KB국민카드 전용 월 990원', NOW());

commit;