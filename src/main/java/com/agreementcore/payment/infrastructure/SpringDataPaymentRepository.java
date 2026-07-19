package com.agreementcore.payment.infrastructure;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface SpringDataPaymentRepository extends JpaRepository<PaymentJpaEntity, UUID> {
    boolean existsByExternalPaymentReference(String reference);

    @EntityGraph(attributePaths = "allocations")
    Page<PaymentJpaEntity> findByAgreementId(UUID agreementId, Pageable pageable);

    long countByAgreementId(UUID agreementId);
}
