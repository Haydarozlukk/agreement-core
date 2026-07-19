package com.agreementcore.payment.domain;

import com.agreementcore.agreement.domain.Agreement;
import com.agreementcore.agreement.domain.AgreementId;
import com.agreementcore.agreement.domain.AgreementNumber;
import com.agreementcore.agreement.domain.AllocationPlan;
import com.agreementcore.customer.domain.CustomerId;
import com.agreementcore.shared.domain.DomainException;
import com.agreementcore.shared.domain.Money;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentTest {
    @Test
    void recordsImmutableAllocationsFromAgreementPlan() {
        Agreement agreement = activeAgreement();
        AllocationPlan plan = agreement.allocatePayment(
                Money.of("75.00", "TRY"), Instant.parse("2026-02-01T10:00:00Z"));

        Payment payment = Payment.record(PaymentId.random(), agreement.id(),
                new ExternalPaymentReference("BANK-2026-0001"), Money.of("75.00", "TRY"),
                LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 1),
                Instant.parse("2026-02-01T10:00:00Z"), plan);

        assertThat(payment.allocations()).hasSize(2);
        assertThat(payment.allocations()).extracting(item -> item.amount().amount().toPlainString())
                .containsExactly("50.00", "25.00");
        assertThat(payment.amount()).isEqualTo(Money.of("75.00", "TRY"));
    }

    @Test
    void rejectsFutureDatedPayment() {
        Agreement agreement = activeAgreement();
        AllocationPlan plan = agreement.allocatePayment(
                Money.of("25.00", "TRY"), Instant.parse("2026-02-01T10:00:00Z"));

        assertThatThrownBy(() -> Payment.record(PaymentId.random(), agreement.id(),
                new ExternalPaymentReference("BANK-2026-0002"), Money.of("25.00", "TRY"),
                LocalDate.of(2026, 2, 2), LocalDate.of(2026, 2, 1),
                Instant.parse("2026-02-01T10:00:00Z"), plan))
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.code()).isEqualTo("FUTURE_DATED_PAYMENT"));
    }

    private static Agreement activeAgreement() {
        Agreement agreement = Agreement.draft(AgreementId.random(),
                new AgreementNumber("AGR-2026-0002"), CustomerId.random(),
                Money.of("100.00", "TRY"), LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 2, 1), 2, Instant.parse("2026-01-01T10:00:00Z"));
        agreement.generateInstallmentSchedule();
        agreement.activate(Instant.parse("2026-01-02T10:00:00Z"));
        return agreement;
    }
}
