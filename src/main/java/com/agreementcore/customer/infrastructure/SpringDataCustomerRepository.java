package com.agreementcore.customer.infrastructure;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

interface SpringDataCustomerRepository extends JpaRepository<CustomerJpaEntity, UUID> {
    boolean existsByCustomerNumber(String customerNumber);

    @Query("select c from CustomerJpaEntity c where :query is null "
            + "or lower(c.customerNumber) like lower(concat('%', :query, '%')) "
            + "or lower(c.name) like lower(concat('%', :query, '%')) "
            + "or lower(c.email) like lower(concat('%', :query, '%'))")
    Page<CustomerJpaEntity> search(@Param("query") String query, Pageable pageable);

    @Query("select count(c) from CustomerJpaEntity c where :query is null "
            + "or lower(c.customerNumber) like lower(concat('%', :query, '%')) "
            + "or lower(c.name) like lower(concat('%', :query, '%')) "
            + "or lower(c.email) like lower(concat('%', :query, '%'))")
    long countSearch(@Param("query") String query);
}
