package com.agreementcore.shared.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyTest {
    @Test
    void normalizesScaleAndRoundsHalfUp() {
        Money money = Money.of("10.125", "TRY");
        assertThat(money.amount()).isEqualByComparingTo("10.13");
        assertThat(money.amount().scale()).isEqualTo(2);
    }

    @Test
    void normalizedValuesAvoidBigDecimalEqualsScaleTrap() {
        assertThat(Money.of("2.0", "TRY")).isEqualTo(Money.of("2.00", "TRY"));
    }

    @Test
    void rejectsArithmeticAcrossCurrencies() {
        assertThatThrownBy(() -> Money.of("10.00", "TRY").add(Money.of("1.00", "USD")))
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.code()).isEqualTo("CURRENCY_MISMATCH"));
    }
}
