-- Stock 테이블 생성
CREATE TABLE stock (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(20) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    price BIGINT NOT NULL,
    price_yesterday BIGINT NOT NULL,
    volume BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- StockView 테이블 생성
CREATE TABLE stock_view (
    id BIGSERIAL PRIMARY KEY,
    stock_id BIGINT NOT NULL,
    viewed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_stock_view_stock FOREIGN KEY (stock_id) REFERENCES stock(id) ON DELETE CASCADE
);

-- 코멘트 추가
COMMENT ON TABLE stock IS '주식 종목 정보';
COMMENT ON TABLE stock_view IS '주식 조회 이력';

COMMENT ON COLUMN stock.code IS '종목 코드';
COMMENT ON COLUMN stock.name IS '종목명';
COMMENT ON COLUMN stock.price IS '현재가';
COMMENT ON COLUMN stock.price_yesterday IS '전일 종가';
COMMENT ON COLUMN stock.volume IS '거래량';
