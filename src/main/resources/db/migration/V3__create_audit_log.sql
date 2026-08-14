CREATE TABLE audit_log (
    id UUID PRIMARY KEY,
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,
    username VARCHAR(50) NOT NULL,
    http_method VARCHAR(10) NOT NULL,
    path VARCHAR(500) NOT NULL,
    status_code INTEGER NOT NULL,
    remote_address VARCHAR(45)
);

CREATE INDEX idx_audit_log_occurred_at ON audit_log(occurred_at);
