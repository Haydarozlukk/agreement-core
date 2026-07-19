package com.agreementcore.payment.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "payment_allocations")
class PaymentAllocationJpaEntity {
    @Id
    UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_id", nullable = false)
    PaymentJpaEntity payment;
    @Column(name = "installment_id", nullable = false)
    UUID installmentId;
    @Column(nullable = false, precision = 19, scale = 2)
    BigDecimal amount;

    protected PaymentAllocationJpaEntity() {
    }
}
