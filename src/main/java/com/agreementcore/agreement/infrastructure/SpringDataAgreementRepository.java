package com.agreementcore.agreement.infrastructure;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

    /**
     * Deliberately no {@code @EntityGraph} here: eagerly fetching the installments collection
     * together with {@code Pageable} would force Hibernate into in-memory pagination. Installments
     * are lazy-loaded per row when the response is built instead (acceptable at this list size;
     * richer paginated queries are a roadmap item).
     */
    Page<AgreementJpaEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
