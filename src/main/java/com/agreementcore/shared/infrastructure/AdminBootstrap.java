package com.agreementcore.shared.infrastructure;

import com.agreementcore.user.application.CreateUserAccountCommand;
import com.agreementcore.user.application.UserAccountApplicationService;
import com.agreementcore.user.application.UserAccountRepository;
import com.agreementcore.user.domain.UserRole;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Creates the first ADMIN account from environment configuration on a database that has none yet.
 * Without this, a fresh deployment would have no way to obtain a token, since account creation
 * itself requires ADMIN authentication.
 */
@Component
public class AdminBootstrap implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final UserAccountRepository userAccountRepository;
    private final UserAccountApplicationService userAccountApplicationService;
    private final String bootstrapUsername;
    private final String bootstrapPassword;

    public AdminBootstrap(UserAccountRepository userAccountRepository,
            UserAccountApplicationService userAccountApplicationService,
            @Value("${agreement-core.admin-bootstrap.username:}") String bootstrapUsername,
            @Value("${agreement-core.admin-bootstrap.password:}") String bootstrapPassword) {
        this.userAccountRepository = userAccountRepository;
        this.userAccountApplicationService = userAccountApplicationService;
        this.bootstrapUsername = bootstrapUsername;
        this.bootstrapPassword = bootstrapPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (userAccountRepository.anyExists()) {
            return;
        }
        if (bootstrapUsername.isBlank() || bootstrapPassword.isBlank()) {
            log.warn("No user accounts exist and ADMIN_BOOTSTRAP_USERNAME/ADMIN_BOOTSTRAP_PASSWORD are not set. "
                    + "The API has no way to authenticate until an admin account is created.");
            return;
        }
        userAccountApplicationService.create(
                new CreateUserAccountCommand(bootstrapUsername, bootstrapPassword, UserRole.ADMIN));
        log.info("Bootstrapped initial ADMIN account '{}'", bootstrapUsername.toLowerCase());
    }
}
