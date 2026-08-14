package com.agreementcore.shared.infrastructure;

import com.agreementcore.user.domain.UserAccount;
import com.agreementcore.user.domain.UserId;
import com.agreementcore.user.domain.UserRole;
import org.junit.jupiter.api.Test;

import java.time.Clock;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {
    private final Clock clock = Clock.systemUTC();
    private final JwtService jwtService = new JwtService(
            new JwtProperties("unit-test-secret-key-at-least-32-characters-long", 60), clock);

    @Test
    void issuesAParsableTokenCarryingUsernameAndRole() {
        UserAccount account = UserAccount.create(UserId.random(), "operator1", "hash", UserRole.OPERATOR,
                clock.instant());

        String token = jwtService.issue(account);

        JwtService.JwtPrincipal principal = jwtService.parse(token).orElseThrow();
        assertThat(principal.username()).isEqualTo("operator1");
        assertThat(principal.role()).isEqualTo("OPERATOR");
    }

    @Test
    void rejectsTamperedTokens() {
        UserAccount account = UserAccount.create(UserId.random(), "operator1", "hash", UserRole.OPERATOR,
                clock.instant());
        String token = jwtService.issue(account) + "tampered";

        assertThat(jwtService.parse(token)).isEmpty();
    }

    @Test
    void rejectsAShortSecretAtConstruction() {
        org.assertj.core.api.Assertions.assertThatThrownBy(
                        () -> new JwtService(new JwtProperties("too-short", 60), clock))
                .isInstanceOf(IllegalStateException.class);
    }
}
