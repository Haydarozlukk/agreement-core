package com.agreementcore.payment.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface SpringDataPaymentReversalRepository extends JpaRepository<PaymentReversalJpaEntity, UUID> {
    boolean existsByPaymentId(UUID paymentId);
}
