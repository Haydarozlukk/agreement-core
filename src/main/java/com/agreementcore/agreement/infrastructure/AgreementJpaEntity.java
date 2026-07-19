package com.agreementcore.agreement.infrastructure;

import com.agreementcore.agreement.domain.AgreementLifecycleStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "agreements")
class AgreementJpaEntity {
    @Id
    UUID id;
    @Version
    Long version;
    @Column(name = "agreement_number", nullable = false, unique = true, length = 50)
    String agreementNumber;
    @Column(name = "customer_id", nullable = false)
    UUID customerId;
    @Column(name = "total_amount", nullable = false, precision = 19, scale = 2)
    BigDecimal totalAmount;
    @Column(nullable = false, length = 3)
    String currency;
    @Column(name = "agreement_date", nullable = false)
    LocalDate agreementDate;
    @Column(name = "first_due_date", nullable = false)
    LocalDate firstDueDate;
    @Column(name = "installment_count", nullable = false)
    int installmentCount;
    @Enumerated(EnumType.STRING)
    @Column(name = "lifecycle_status", nullable = false, length = 20)
    AgreementLifecycleStatus lifecycleStatus;
    @Column(name = "created_at", nullable = false)
    Instant createdAt;
    @Column(name = "activated_at")
    Instant activatedAt;
    @Column(name = "closed_at")
    Instant closedAt;
    @Column(name = "cancelled_at")
    Instant cancelledAt;
    @Column(name = "cancellation_reason", length = 500)
    String cancellationReason;

    @OneToMany(mappedBy = "agreement", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sequenceNumber ASC")
    List<InstallmentJpaEntity> installments = new ArrayList<>();

    protected AgreementJpaEntity() {
    }
}
