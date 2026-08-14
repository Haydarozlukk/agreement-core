CREATE TABLE payment_reversals (
    id UUID PRIMARY KEY,
    payment_id UUID NOT NULL UNIQUE REFERENCES payments(id),
    reason VARCHAR(500) NOT NULL,
    reversed_at TIMESTAMP WITH TIME ZONE NOT NULL
);
