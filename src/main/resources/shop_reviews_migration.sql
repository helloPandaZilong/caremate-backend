-- =============================================================
-- CareMate — 수리점 별점(shop_reviews) 추가 스키마
-- repair_orders 1:1 (주문 하나당 별점 최대 1개)
-- =============================================================

-- -------------------------------------------------------------
-- 4.x shop_reviews  (repair_orders 1:1)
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
-- repair_shops 평점 캐시 컬럼 추가
-- -------------------------------------------------------------
ALTER TABLE repair_shops
    ADD COLUMN avg_rating   DECIMAL(3,2) NOT NULL DEFAULT 0 COMMENT '평균 별점 캐시' AFTER fee_rate,
    ADD COLUMN review_count INT          NOT NULL DEFAULT 0 COMMENT '별점 개수 캐시' AFTER avg_rating;
