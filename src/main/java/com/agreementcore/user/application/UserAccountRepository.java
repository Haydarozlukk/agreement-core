package com.agreementcore.user.application;

import com.agreementcore.user.domain.UserAccount;
import com.agreementcore.user.domain.UserId;

import java.util.List;
import java.util.Optional;

public interface UserAccountRepository {
    UserAccount save(UserAccount userAccount);
    Optional<UserAccount> findById(UserId id);
    Optional<UserAccount> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean anyExists();
    List<UserAccount> findAll();
}
