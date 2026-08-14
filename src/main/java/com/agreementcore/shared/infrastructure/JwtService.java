package com.agreementcore.shared.infrastructure;

import com.agreementcore.user.domain.UserAccount;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

@Component
public class JwtService {
    private static final int MIN_SECRET_LENGTH = 32;

    private final SecretKey key;
    private final Duration expiration;
    private final Clock clock;

    public JwtService(JwtProperties properties, Clock clock) {
        if (properties.secret() == null || properties.secret().length() < MIN_SECRET_LENGTH) {
            throw new IllegalStateException(
                    "agreement-core.jwt.secret must be configured with at least " + MIN_SECRET_LENGTH
                            + " characters (set the JWT_SECRET environment variable)");
        }
        this.key = Keys.hmacShaKeyFor(properties.secret().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        this.expiration = Duration.ofMinutes(properties.expirationMinutes());
        this.clock = clock;
    }

    public String issue(UserAccount userAccount) {
        Instant now = clock.instant();
        return Jwts.builder()
                .subject(userAccount.username())
                .claim("uid", userAccount.id().value().toString())
                .claim("role", userAccount.role().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(expiration)))
                .signWith(key)
                .compact();
    }

    public Optional<JwtPrincipal> parse(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            return Optional.of(new JwtPrincipal(claims.getSubject(), claims.get("role", String.class)));
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    public record JwtPrincipal(String username, String role) {
    }
}
