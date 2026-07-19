package com.agreementcore.payment.infrastructure;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "payments")
class PaymentJpaEntity {
    @Id
    UUID id;
    @Column(name = "agreement_id", nullable = false)
    UUID agreementId;
    @Column(name = "external_payment_reference", nullable = false, unique = true, length = 100)
    String externalPaymentReference;
    @Column(nullable = false, precision = 19, scale = 2)
    BigDecimal amount;
    @Column(nullable = false, length = 3)
    String currency;
    @Column(name = "payment_date", nullable = false)
    LocalDate paymentDate;
    @Column(name = "recorded_at", nullable = false)
    Instant recordedAt;
    @OneToMany(mappedBy = "payment", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    List<PaymentAllocationJpaEntity> allocations = new ArrayList<>();

    protected PaymentJpaEntity() {
    }
}
