CREATE TABLE customers (
    id UUID PRIMARY KEY,
    customer_number VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(200) NOT NULL,
    email VARCHAR(320) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT chk_customer_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE TABLE agreements (
    id UUID PRIMARY KEY,
    version BIGINT NOT NULL DEFAULT 0,
    agreement_number VARCHAR(50) NOT NULL UNIQUE,
    customer_id UUID NOT NULL REFERENCES customers(id),
    total_amount NUMERIC(19, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    agreement_date DATE NOT NULL,
    first_due_date DATE NOT NULL,
    installment_count INTEGER NOT NULL,
    lifecycle_status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    activated_at TIMESTAMP WITH TIME ZONE,
    closed_at TIMESTAMP WITH TIME ZONE,
    cancelled_at TIMESTAMP WITH TIME ZONE,
    cancellation_reason VARCHAR(500),
    CONSTRAINT chk_agreement_amount CHECK (total_amount > 0),
    CONSTRAINT chk_installment_count CHECK (installment_count BETWEEN 1 AND 120),
    CONSTRAINT chk_agreement_currency CHECK (currency IN ('TRY', 'USD', 'EUR')),
    CONSTRAINT chk_agreement_lifecycle CHECK (lifecycle_status IN ('DRAFT', 'ACTIVE', 'CLOSED', 'CANCELLED'))
);

CREATE INDEX idx_agreements_customer_id ON agreements(customer_id);

CREATE TABLE installments (
    id UUID PRIMARY KEY,
    agreement_id UUID NOT NULL REFERENCES agreements(id),
    sequence_number INTEGER NOT NULL,
    due_date DATE NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    paid_amount NUMERIC(19, 2) NOT NULL DEFAULT 0,
    CONSTRAINT uq_installment_sequence UNIQUE (agreement_id, sequence_number),
    CONSTRAINT chk_installment_amount CHECK (amount > 0),
    CONSTRAINT chk_installment_paid CHECK (paid_amount >= 0 AND paid_amount <= amount)
);

CREATE INDEX idx_installments_agreement_due ON installments(agreement_id, due_date);

CREATE TABLE payments (
    id UUID PRIMARY KEY,
    agreement_id UUID NOT NULL REFERENCES agreements(id),
    external_payment_reference VARCHAR(100) NOT NULL UNIQUE,
    amount NUMERIC(19, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    payment_date DATE NOT NULL,
    recorded_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT chk_payment_amount CHECK (amount > 0),
    CONSTRAINT chk_payment_currency CHECK (currency IN ('TRY', 'USD', 'EUR'))
);

CREATE INDEX idx_payments_agreement_recorded ON payments(agreement_id, recorded_at);

CREATE TABLE payment_allocations (
    id UUID PRIMARY KEY,
    payment_id UUID NOT NULL REFERENCES payments(id),
    installment_id UUID NOT NULL REFERENCES installments(id),
    amount NUMERIC(19, 2) NOT NULL,
    CONSTRAINT uq_payment_installment UNIQUE (payment_id, installment_id),
    CONSTRAINT chk_allocation_amount CHECK (amount > 0)
);

CREATE INDEX idx_allocations_installment ON payment_allocations(installment_id);
