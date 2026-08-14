package com.agreementcore.agreement.domain;

import com.agreementcore.customer.domain.CustomerId;
import com.agreementcore.shared.domain.DomainException;
import com.agreementcore.shared.domain.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AgreementTest {
    private static final Instant CREATED_AT = Instant.parse("2026-01-01T10:00:00Z");

    @Test
    void generatesExactMonthlyScheduleAndAssignsRemainderToLastInstallment() {
        Agreement agreement = draft("1000.00", 3, LocalDate.of(2026, 1, 31));
        agreement.generateInstallmentSchedule();

        assertThat(agreement.installments()).extracting(item -> item.amount().amount().toPlainString())
                .containsExactly("333.33", "333.33", "333.34");
        assertThat(agreement.installments()).extracting(Installment::dueDate)
                .containsExactly(LocalDate.of(2026, 1, 31), LocalDate.of(2026, 2, 28),
                        LocalDate.of(2026, 3, 31));
        assertThat(agreement.remainingBalance()).isEqualTo(Money.of("1000.00", "TRY"));
    }

    @Test
    void rejectsGeneratingScheduleTwice() {
        Agreement agreement = draft("100.00", 2, LocalDate.of(2026, 2, 1));
        agreement.generateInstallmentSchedule();

        assertThatThrownBy(agreement::generateInstallmentSchedule)
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.code()).isEqualTo("INSTALLMENT_PLAN_ALREADY_EXISTS"));
    }

    @Test
    void rejectsMoreInstallmentsThanAvailableMinorUnits() {
        assertThatThrownBy(() -> draft("0.05", 6, LocalDate.of(2026, 2, 1)))
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.code()).isEqualTo("AMOUNT_TOO_SMALL_FOR_INSTALLMENTS"));
    }

    @Test
    void allocatesPartialPaymentToOldestInstallments() {
        Agreement agreement = activeAgreement("1000.00", 3, LocalDate.of(2026, 2, 1));
        AllocationPlan plan = agreement.allocatePayment(
                Money.of("500.00", "TRY"), Instant.parse("2026-02-10T10:00:00Z"));

        assertThat(plan.entries()).hasSize(2);
        assertThat(agreement.installments()).extracting(Installment::status)
                .containsExactly(InstallmentStatus.PAID, InstallmentStatus.PARTIALLY_PAID,
                        InstallmentStatus.PENDING);
        assertThat(agreement.installments()).extracting(item -> item.paidAmount().amount().toPlainString())
                .containsExactly("333.33", "166.67", "0.00");
        assertThat(agreement.remainingBalance()).isEqualTo(Money.of("500.00", "TRY"));
        assertThat(agreement.lifecycleStatus()).isEqualTo(AgreementLifecycleStatus.ACTIVE);
    }

    @Test
    void closesAgreementAfterFullPayment() {
        Agreement agreement = activeAgreement("100.00", 2, LocalDate.of(2026, 2, 1));
        Instant paidAt = Instant.parse("2026-02-01T12:00:00Z");
        agreement.allocatePayment(Money.of("100.00", "TRY"), paidAt);

        assertThat(agreement.lifecycleStatus()).isEqualTo(AgreementLifecycleStatus.CLOSED);
        assertThat(agreement.closedAt()).isEqualTo(paidAt);
        assertThat(agreement.remainingBalance()).isEqualTo(Money.of("0.00", "TRY"));
    }

    @Test
    void rejectsOverpaymentWithoutMutatingInstallments() {
        Agreement agreement = activeAgreement("100.00", 2, LocalDate.of(2026, 2, 1));

        assertThatThrownBy(() -> agreement.allocatePayment(
                Money.of("100.01", "TRY"), Instant.parse("2026-02-01T12:00:00Z")))
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.code()).isEqualTo("PAYMENT_EXCEEDS_REMAINING_BALANCE"));
        assertThat(agreement.remainingBalance()).isEqualTo(Money.of("100.00", "TRY"));
    }

    @Test
    void derivesOverdueWithoutChangingPersistedLifecycle() {
        Agreement agreement = activeAgreement("100.00", 2, LocalDate.of(2026, 2, 1));

        assertThat(agreement.delinquencyStatus(LocalDate.of(2026, 2, 1)))
                .isEqualTo(DelinquencyStatus.CURRENT);
        assertThat(agreement.delinquencyStatus(LocalDate.of(2026, 2, 2)))
                .isEqualTo(DelinquencyStatus.OVERDUE);
        assertThat(agreement.lifecycleStatus()).isEqualTo(AgreementLifecycleStatus.ACTIVE);
    }

    @Test
    void onlyDraftAgreementCanBeCancelled() {
        Agreement agreement = draft("100.00", 2, LocalDate.of(2026, 2, 1));
        Instant cancelledAt = Instant.parse("2026-01-02T12:00:00Z");
        agreement.cancel(new CancellationReason("Customer withdrew before activation"), cancelledAt);

        assertThat(agreement.lifecycleStatus()).isEqualTo(AgreementLifecycleStatus.CANCELLED);
        assertThat(agreement.cancelledAt()).isEqualTo(cancelledAt);
        assertThat(agreement.cancellationReason().value()).isEqualTo("Customer withdrew before activation");
        assertThat(agreement.delinquencyStatus(LocalDate.of(2026, 3, 1)))
                .isEqualTo(DelinquencyStatus.NOT_APPLICABLE);
    }

    @Test
    void reversingTheOnlyPaymentReopensAClosedAgreement() {
        Agreement agreement = activeAgreement("100.00", 2, LocalDate.of(2026, 2, 1));
        Instant paidAt = Instant.parse("2026-02-01T12:00:00Z");
        AllocationPlan plan = agreement.allocatePayment(Money.of("100.00", "TRY"), paidAt);
        assertThat(agreement.lifecycleStatus()).isEqualTo(AgreementLifecycleStatus.CLOSED);

        agreement.reversePayment(plan.entries(), Instant.parse("2026-02-02T10:00:00Z"));

        assertThat(agreement.lifecycleStatus()).isEqualTo(AgreementLifecycleStatus.ACTIVE);
        assertThat(agreement.closedAt()).isNull();
        assertThat(agreement.remainingBalance()).isEqualTo(Money.of("100.00", "TRY"));
        assertThat(agreement.installments()).extracting(Installment::status)
                .containsExactly(InstallmentStatus.PENDING, InstallmentStatus.PENDING);
    }

    @Test
    void reversingAPartialPaymentLeavesAgreementActive() {
        Agreement agreement = activeAgreement("100.00", 2, LocalDate.of(2026, 2, 1));
        AllocationPlan plan = agreement.allocatePayment(
                Money.of("60.00", "TRY"), Instant.parse("2026-02-01T12:00:00Z"));

        agreement.reversePayment(plan.entries(), Instant.parse("2026-02-02T10:00:00Z"));

        assertThat(agreement.lifecycleStatus()).isEqualTo(AgreementLifecycleStatus.ACTIVE);
        assertThat(agreement.remainingBalance()).isEqualTo(Money.of("100.00", "TRY"));
        assertThat(agreement.installments()).extracting(item -> item.paidAmount().amount().toPlainString())
                .containsExactly("0.00", "0.00");
    }

    @Test
    void rejectsReversalOnAnAgreementThatNeverAcceptedPayment() {
        Agreement agreement = draft("100.00", 2, LocalDate.of(2026, 2, 1));

        assertThatThrownBy(() -> agreement.reversePayment(List.of(), Instant.parse("2026-02-02T10:00:00Z")))
                .isInstanceOfSatisfying(DomainException.class, error -> assertThat(error.code())
                        .isEqualTo("AGREEMENT_PAYMENT_REVERSAL_NOT_ALLOWED"));
    }

    @Test
    void accruesNoPenaltyBeforeAnInstallmentIsOverdue() {
        Agreement agreement = activeAgreement("300.00", 3, LocalDate.of(2026, 2, 1));

        assertThat(agreement.accruedPenalty(LocalDate.of(2026, 2, 1), new BigDecimal("0.001")))
                .isEqualTo(Money.of("0.00", "TRY"));
    }

    @Test
    void accruesDailyRatePenaltyOnOverdueRemainingAmount() {
        Agreement agreement = activeAgreement("300.00", 3, LocalDate.of(2026, 2, 1));

        Money penalty = agreement.accruedPenalty(LocalDate.of(2026, 2, 11), new BigDecimal("0.001"));

        assertThat(penalty).isEqualTo(Money.of("1.00", "TRY"));
    }

    @Test
    void sumsPenaltyAcrossMultipleOverdueInstallmentsButExcludesNotYetDueOnes() {
        Agreement agreement = activeAgreement("300.00", 3, LocalDate.of(2026, 2, 1));

        // Installment 1 (due 2026-02-01): 38 days late * 0.001 * 100.00 = 3.80
        // Installment 2 (due 2026-03-01): 10 days late * 0.001 * 100.00 = 1.00
        // Installment 3 (due 2026-04-01): not yet due as of 2026-03-11, excluded.
        Money penalty = agreement.accruedPenalty(LocalDate.of(2026, 3, 11), new BigDecimal("0.001"));

        assertThat(penalty).isEqualTo(Money.of("4.80", "TRY"));
    }

    private static Agreement activeAgreement(String amount, int count, LocalDate firstDueDate) {
        Agreement agreement = draft(amount, count, firstDueDate);
        agreement.generateInstallmentSchedule();
        agreement.activate(Instant.parse("2026-01-02T10:00:00Z"));
        return agreement;
    }

    private static Agreement draft(String amount, int count, LocalDate firstDueDate) {
        return Agreement.draft(AgreementId.random(), new AgreementNumber("AGR-2026-0001"),
                CustomerId.random(), Money.of(amount, "TRY"), LocalDate.of(2026, 1, 1),
                firstDueDate, count, CREATED_AT);
    }
}
