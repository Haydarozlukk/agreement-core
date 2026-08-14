CREATE TABLE ledger_entries (
    id UUID PRIMARY KEY,
    agreement_id UUID NOT NULL REFERENCES agreements(id),
    account VARCHAR(20) NOT NULL,
    direction VARCHAR(10) NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    reference_type VARCHAR(30) NOT NULL,
    reference_id UUID NOT NULL,
    posted_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT chk_ledger_account CHECK (account IN ('RECEIVABLE', 'CASH', 'REVENUE')),
    CONSTRAINT chk_ledger_direction CHECK (direction IN ('DEBIT', 'CREDIT')),
    CONSTRAINT chk_ledger_amount CHECK (amount > 0),
    CONSTRAINT chk_ledger_currency CHECK (currency IN ('TRY', 'USD', 'EUR')),
    CONSTRAINT chk_ledger_reference_type
        CHECK (reference_type IN ('AGREEMENT_ACTIVATED', 'PAYMENT', 'PAYMENT_REVERSAL'))
);

CREATE INDEX idx_ledger_entries_agreement_posted ON ledger_entries(agreement_id, posted_at);
