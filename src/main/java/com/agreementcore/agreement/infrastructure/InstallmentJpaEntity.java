package com.agreementcore.agreement.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "installments")
class InstallmentJpaEntity {
    @Id
    UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agreement_id", nullable = false)
    AgreementJpaEntity agreement;
    @Column(name = "sequence_number", nullable = false)
    int sequenceNumber;
    @Column(name = "due_date", nullable = false)
    LocalDate dueDate;
    @Column(nullable = false, precision = 19, scale = 2)
    BigDecimal amount;
    @Column(name = "paid_amount", nullable = false, precision = 19, scale = 2)
    BigDecimal paidAmount;

    protected InstallmentJpaEntity() {
    }
}
