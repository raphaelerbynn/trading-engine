DROP TABLE IF EXISTS exchanges CASCADE;
DROP TABLE IF EXISTS exchange_products CASCADE;

CREATE TABLE IF NOT EXISTS exchanges (
    id UUID NOT NULL PRIMARY KEY,
    code VARCHAR(10) NOT NULL,
    name VARCHAR(255) NOT NULL,
    url VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS exchange_products (
    id UUID NOT NULL PRIMARY KEY,
    exchange_id UUID NOT NULL REFERENCES exchanges(id),
    ticker VARCHAR(10) NOT NULL,
    bid_price MONEY,
    ask_price MONEY,
    sell_limit INTEGER,
    buy_limit INTEGER,
    max_price_shift MONEY,
    last_traded_price MONEY,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP
);

CREATE INDEX IF NOT EXISTS exchanges_code_idx ON exchanges (code);

CREATE INDEX IF NOT EXISTS exchange_products_ticker_idx ON exchange_products (ticker);
CREATE INDEX IF NOT EXISTS exchange_products_exchange_id_ticker_idx ON exchange_products (exchange_id, ticker);
