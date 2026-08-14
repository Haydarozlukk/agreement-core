package com.agreementcore.user.application;

import com.agreementcore.shared.application.ApplicationException;
import com.agreementcore.user.domain.UserAccount;
import com.agreementcore.user.domain.UserId;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class UserAccountApplicationService {
    private static final int MIN_PASSWORD_LENGTH = 10;

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public UserAccountApplicationService(UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder, Clock clock) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Transactional
    public UserAccount create(CreateUserAccountCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        if (command.rawPassword() == null || command.rawPassword().length() < MIN_PASSWORD_LENGTH) {
            throw new ApplicationException("WEAK_PASSWORD",
                    "Password must be at least " + MIN_PASSWORD_LENGTH + " characters");
        }
        if (userAccountRepository.existsByUsername(command.username().toLowerCase())) {
            throw new ApplicationException("USERNAME_ALREADY_EXISTS",
                    "Username already exists: " + command.username());
        }
        UserAccount userAccount = UserAccount.create(UserId.random(), command.username(),
                passwordEncoder.encode(command.rawPassword()), command.role(), clock.instant());
        return userAccountRepository.save(userAccount);
    }

    @Transactional(readOnly = true)
    public List<UserAccount> list() {
        return userAccountRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<UserAccount> verifyCredentials(String username, String rawPassword) {
        return userAccountRepository.findByUsername(username)
                .filter(UserAccount::active)
                .filter(account -> passwordEncoder.matches(rawPassword, account.passwordHash()));
    }
}
