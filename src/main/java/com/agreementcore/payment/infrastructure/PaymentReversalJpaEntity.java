package com.agreementcore.payment.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payment_reversals")
class PaymentReversalJpaEntity {
    @Id
    UUID id;
    @Column(name = "payment_id", nullable = false, unique = true)
    UUID paymentId;
    @Column(nullable = false, length = 500)
    String reason;
    @Column(name = "reversed_at", nullable = false)
    Instant reversedAt;

    protected PaymentReversalJpaEntity() {
    }
}
