package com.agreementcore.ledger.infrastructure;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface SpringDataLedgerRepository extends JpaRepository<LedgerEntryJpaEntity, UUID> {
    Page<LedgerEntryJpaEntity> findByAgreementIdOrderByPostedAtDesc(UUID agreementId, Pageable pageable);
    long countByAgreementId(UUID agreementId);
}
