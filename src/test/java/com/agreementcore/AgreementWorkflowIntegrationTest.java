package com.agreementcore;

import com.agreementcore.agreement.application.AgreementApplicationService;
import com.agreementcore.agreement.application.CreateDraftAgreementCommand;
import com.agreementcore.agreement.domain.Agreement;
import com.agreementcore.customer.application.CreateCustomerCommand;
import com.agreementcore.customer.application.CustomerApplicationService;
import com.agreementcore.customer.domain.Customer;
import com.agreementcore.ledger.application.LedgerApplicationService;
import com.agreementcore.ledger.domain.LedgerDirection;
import com.agreementcore.ledger.domain.LedgerEntry;
import com.agreementcore.payment.application.PaymentApplicationService;
import com.agreementcore.payment.application.RecordPaymentCommand;
import com.agreementcore.payment.domain.Payment;
import com.agreementcore.payment.domain.PaymentReversal;
import com.agreementcore.shared.domain.Money;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class AgreementWorkflowIntegrationTest {
    @Autowired
    CustomerApplicationService customers;
    @Autowired
    AgreementApplicationService agreements;
    @Autowired
    PaymentApplicationService payments;
    @Autowired
    LedgerApplicationService ledger;

    @Test
    void persistsTheCompletePartialPaymentWorkflow() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Customer customer = customers.create(new CreateCustomerCommand(
                "CUS-" + suffix, "Portfolio Customer", suffix + "@example.com"));
        Agreement draft = agreements.createDraft(new CreateDraftAgreementCommand(
                "AGR-" + suffix, customer.id().value(), new BigDecimal("100.00"), "TRY",
                LocalDate.now().minusDays(1), LocalDate.now(), 2));

        agreements.generateSchedule(draft.id());
        agreements.activate(draft.id());
        Payment payment = payments.record(new RecordPaymentCommand(draft.id().value(),
                "BANK-" + suffix, new BigDecimal("75.00"), "TRY", LocalDate.now()));

        Agreement reloaded = agreements.get(draft.id());
        assertThat(payment.allocations()).hasSize(2);
        assertThat(reloaded.remainingBalance()).isEqualTo(Money.of("25.00", "TRY"));
        assertThat(reloaded.installments()).extracting(item -> item.paidAmount().amount().toPlainString())
                .containsExactly("50.00", "25.00");
        assertThat(payments.list(draft.id(), 0, 20).totalElements()).isEqualTo(1);

        assertThat(customers.list(suffix, 0, 20).totalElements()).isEqualTo(1);
        assertThat(customers.list(suffix, 0, 20).content()).extracting(Customer::id).containsExactly(customer.id());
        assertThat(agreements.list(0, 20).content()).extracting(Agreement::id).contains(draft.id());
    }

    @Test
    void postsABalancedLedgerAndReversalReopensAClosedAgreement() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Customer customer = customers.create(new CreateCustomerCommand(
                "CUS-" + suffix, "Ledger Customer", suffix + "@example.com"));
        Agreement draft = agreements.createDraft(new CreateDraftAgreementCommand(
                "AGR-" + suffix, customer.id().value(), new BigDecimal("100.00"), "TRY",
                LocalDate.now().minusDays(1), LocalDate.now(), 2));
        agreements.generateSchedule(draft.id());
        agreements.activate(draft.id());

        Payment payment = payments.record(new RecordPaymentCommand(draft.id().value(),
                "BANK-" + suffix, new BigDecimal("100.00"), "TRY", LocalDate.now()));
        assertThat(agreements.get(draft.id()).lifecycleStatus().name()).isEqualTo("CLOSED");

        PaymentReversal reversal = payments.reverse(payment.id(), "Bounced check");

        Agreement reopened = agreements.get(draft.id());
        assertThat(reopened.lifecycleStatus().name()).isEqualTo("ACTIVE");
        assertThat(reopened.remainingBalance()).isEqualTo(Money.of("100.00", "TRY"));
        assertThat(reversal.reason()).isEqualTo("Bounced check");

        var entries = ledger.list(draft.id(), 0, 20).content();
        assertThat(entries).hasSize(6);
        Money debitTotal = Money.zero(java.util.Currency.getInstance("TRY"));
        Money creditTotal = Money.zero(java.util.Currency.getInstance("TRY"));
        for (LedgerEntry entry : entries) {
            if (entry.direction() == LedgerDirection.DEBIT) debitTotal = debitTotal.add(entry.amount());
            else creditTotal = creditTotal.add(entry.amount());
        }
        assertThat(debitTotal).isEqualTo(creditTotal);
        assertThat(debitTotal).isEqualTo(Money.of("300.00", "TRY"));
    }
}
