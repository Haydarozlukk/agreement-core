package com.agreementcore.agreement.infrastructure;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface SpringDataAgreementRepository extends JpaRepository<AgreementJpaEntity, UUID> {
    @Override
    @EntityGraph(attributePaths = "installments")
    Optional<AgreementJpaEntity> findById(UUID id);

    @EntityGraph(attributePaths = "installments")
    List<AgreementJpaEntity> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);

    boolean existsByAgreementNumber(String agreementNumber);
}
