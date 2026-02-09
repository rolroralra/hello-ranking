-- Stock 테이블 인덱스
CREATE INDEX idx_stock_code ON stock(code);
CREATE INDEX idx_stock_price ON stock(price DESC);
CREATE INDEX idx_stock_volume ON stock(volume DESC);

-- StockView 테이블 인덱스
CREATE INDEX idx_stock_view_stock_id_viewed_at ON stock_view(stock_id, viewed_at DESC);
CREATE INDEX idx_stock_view_viewed_at ON stock_view(viewed_at DESC);
