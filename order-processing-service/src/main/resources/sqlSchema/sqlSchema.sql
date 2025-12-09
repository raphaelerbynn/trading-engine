CREATE SCHEMA IF NOT EXISTS order_management;

CREATE TABLE IF NOT EXISTS order_management.orders (
    order_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    portfolio_id UUID NOT NULL,

    exchange_order_id VARCHAR(255),

    side VARCHAR(10) NOT NULL,
    type VARCHAR(10) NOT NULL,
    symbol VARCHAR(50) NOT NULL,

    reserved_funds NUMERIC(18,6),
    reserved_holdings NUMERIC(18,6),

    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS order_management.order_splits (
    order_split_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id UUID NOT NULL REFERENCES order_management.orders(order_id),

    exchange_id UUID,
    ratio NUMERIC(10,6) NOT NULL,
    quantity NUMERIC(18,6) NOT NULL,
    price NUMERIC(18,6),
    status VARCHAR(20) NOT NULL,
    exchange_order_id VARCHAR(100),
    cumulative_quantity NUMERIC(18,6) DEFAULT 0,
    cumulative_price NUMERIC(18,6) DEFAULT 0,

    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS order_management.order_executions (
    execution_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_split_id UUID NOT NULL REFERENCES order_management.order_splits(order_split_id),
    exchange_order_id VARCHAR(100),
    quantity NUMERIC(18,6) NOT NULL,
    price NUMERIC(18,6) NOT NULL,
    timestamp TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE(exchange_order_id, timestamp)
);
