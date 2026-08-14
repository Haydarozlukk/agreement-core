package com.agreementcore.user.infrastructure;

import com.agreementcore.user.domain.UserRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "user_accounts")
class UserAccountJpaEntity {
    @Id
    UUID id;
    @Column(nullable = false, unique = true, length = 50)
    String username;
    @Column(name = "password_hash", nullable = false, length = 100)
    String passwordHash;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    UserRole role;
    @Column(nullable = false)
    boolean active;
    @Column(name = "created_at", nullable = false)
    Instant createdAt;

    protected UserAccountJpaEntity() {
    }
}
