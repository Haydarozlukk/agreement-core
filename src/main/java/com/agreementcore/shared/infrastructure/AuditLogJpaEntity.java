package com.agreementcore.shared.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "audit_log")
class AuditLogJpaEntity {
    @Id
    UUID id;
    @Column(name = "occurred_at", nullable = false)
    Instant occurredAt;
    @Column(nullable = false, length = 50)
    String username;
    @Column(name = "http_method", nullable = false, length = 10)
    String httpMethod;
    @Column(nullable = false, length = 500)
    String path;
    @Column(name = "status_code", nullable = false)
    int statusCode;
    @Column(name = "remote_address", length = 45)
    String remoteAddress;

    protected AuditLogJpaEntity() {
    }
}
