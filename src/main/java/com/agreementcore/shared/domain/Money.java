package com.agreementcore.shared.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Objects;
import java.util.Set;

public record Money(BigDecimal amount, Currency currency) implements Comparable<Money> {

    public static final int SCALE = 2;
    public static final RoundingMode ROUNDING_MODE = RoundingMode.HALF_UP;
    private static final Set<String> SUPPORTED_CURRENCIES = Set.of("TRY", "USD", "EUR");

    public Money {
        Objects.requireNonNull(amount, "amount must not be null");
        Objects.requireNonNull(currency, "currency must not be null");
        if (!SUPPORTED_CURRENCIES.contains(currency.getCurrencyCode())) {
            throw new DomainException("UNSUPPORTED_CURRENCY",
                    "Currency is not supported: " + currency.getCurrencyCode());
        }
        amount = amount.setScale(SCALE, ROUNDING_MODE);
        if (amount.signum() < 0) {
            throw new DomainException("NEGATIVE_MONEY", "Money amount must not be negative");
        }
    }

    public static Money of(String amount, String currencyCode) {
        return new Money(new BigDecimal(amount), Currency.getInstance(currencyCode));
    }

    public static Money zero(Currency currency) {
        return new Money(BigDecimal.ZERO, currency);
    }

    public Money add(Money other) {
        requireSameCurrency(other);
        return new Money(amount.add(other.amount), currency);
    }

    public Money subtract(Money other) {
        requireSameCurrency(other);
        if (amount.compareTo(other.amount) < 0) {
            throw new DomainException("NEGATIVE_MONEY_RESULT", "Subtraction would produce negative money");
        }
        return new Money(amount.subtract(other.amount), currency);
    }

    public boolean isZero() {
        return amount.signum() == 0;
    }

    public boolean isPositive() {
        return amount.signum() > 0;
    }

    public boolean isGreaterThan(Money other) {
        return compareTo(other) > 0;
    }

    public Money min(Money other) {
        return compareTo(other) <= 0 ? this : other;
    }

    @Override
    public int compareTo(Money other) {
        requireSameCurrency(other);
        return amount.compareTo(other.amount);
    }

    private void requireSameCurrency(Money other) {
        Objects.requireNonNull(other, "other money must not be null");
        if (!currency.equals(other.currency)) {
            throw new DomainException("CURRENCY_MISMATCH",
                    "Currency mismatch: " + currency.getCurrencyCode() + " and "
                            + other.currency.getCurrencyCode());
        }
    }
}

