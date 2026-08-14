package com.agreementcore.user.infrastructure;

import com.agreementcore.user.application.UserAccountRepository;
import com.agreementcore.user.domain.UserAccount;
import com.agreementcore.user.domain.UserId;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class UserAccountPersistenceAdapter implements UserAccountRepository {
    private final SpringDataUserAccountRepository repository;

    public UserAccountPersistenceAdapter(SpringDataUserAccountRepository repository) {
        this.repository = repository;
    }

    @Override
    public UserAccount save(UserAccount userAccount) {
        UserAccountJpaEntity entity = repository.findById(userAccount.id().value())
                .orElseGet(UserAccountJpaEntity::new);
        entity.id = userAccount.id().value();
        entity.username = userAccount.username();
        entity.passwordHash = userAccount.passwordHash();
        entity.role = userAccount.role();
        entity.active = userAccount.active();
        entity.createdAt = userAccount.createdAt();
        return toDomain(repository.save(entity));
    }

    @Override
    public Optional<UserAccount> findById(UserId id) {
        return repository.findById(id.value()).map(this::toDomain);
    }

    @Override
    public Optional<UserAccount> findByUsername(String username) {
        return repository.findByUsername(username.toLowerCase()).map(this::toDomain);
    }

    @Override
    public boolean existsByUsername(String username) {
        return repository.existsByUsername(username.toLowerCase());
    }

    @Override
    public boolean anyExists() {
        return repository.count() > 0;
    }

    @Override
    public List<UserAccount> findAll() {
        return repository.findAll().stream().map(this::toDomain).toList();
    }

    private UserAccount toDomain(UserAccountJpaEntity entity) {
        return UserAccount.restore(new UserId(entity.id), entity.username, entity.passwordHash,
                entity.role, entity.active, entity.createdAt);
    }
}
