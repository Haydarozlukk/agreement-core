package com.agreementcore.customer.infrastructure;

import com.agreementcore.customer.domain.CustomerStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "customers")
class CustomerJpaEntity {
    @Id
    UUID id;
    @Column(name = "customer_number", nullable = false, unique = true, length = 50)
    String customerNumber;
    @Column(nullable = false, length = 200)
    String name;
    @Column(nullable = false, length = 320)
    String email;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    CustomerStatus status;
    @Column(name = "created_at", nullable = false)
    Instant createdAt;

    protected CustomerJpaEntity() {
    }
}
