package com.agreementcore.ledger.infrastructure;

import com.agreementcore.ledger.domain.LedgerAccount;
import com.agreementcore.ledger.domain.LedgerDirection;
import com.agreementcore.ledger.domain.LedgerReferenceType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ledger_entries")
class LedgerEntryJpaEntity {
    @Id
    UUID id;
    @Column(name = "agreement_id", nullable = false)
    UUID agreementId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    LedgerAccount account;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    LedgerDirection direction;
    @Column(nullable = false, precision = 19, scale = 2)
    BigDecimal amount;
    @Column(nullable = false, length = 3)
    String currency;
    @Enumerated(EnumType.STRING)
    @Column(name = "reference_type", nullable = false, length = 30)
    LedgerReferenceType referenceType;
    @Column(name = "reference_id", nullable = false)
    UUID referenceId;
    @Column(name = "posted_at", nullable = false)
    Instant postedAt;

    protected LedgerEntryJpaEntity() {
    }
}
