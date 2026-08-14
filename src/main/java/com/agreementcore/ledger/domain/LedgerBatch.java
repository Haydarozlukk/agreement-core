package com.agreementcore.ledger.domain;

import com.agreementcore.agreement.domain.AgreementId;
import com.agreementcore.shared.domain.DomainException;
import com.agreementcore.shared.domain.Money;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * A balanced group of ledger entries posted together. Debits must equal credits — that invariant
 * is enforced here, once, rather than trusted from every call site that constructs a batch.
 */
public record LedgerBatch(List<LedgerEntry> entries) {

    public LedgerBatch {
        entries = List.copyOf(Objects.requireNonNull(entries, "entries must not be null"));
        if (entries.isEmpty()) {
            throw new DomainException("EMPTY_LEDGER_BATCH", "Ledger batch must contain entries");
        }
        Money debitTotal = Money.zero(entries.get(0).amount().currency());
        Money creditTotal = Money.zero(entries.get(0).amount().currency());
        for (LedgerEntry entry : entries) {
            if (entry.direction() == LedgerDirection.DEBIT) {
                debitTotal = debitTotal.add(entry.amount());
            } else {
                creditTotal = creditTotal.add(entry.amount());
            }
        }
        if (debitTotal.compareTo(creditTotal) != 0) {
            throw new DomainException("UNBALANCED_LEDGER_BATCH",
                    "Ledger batch debits (" + debitTotal + ") must equal credits (" + creditTotal + ")");
        }
    }

    public static LedgerBatch forAgreementActivation(AgreementId agreementId, Money amount, Instant postedAt) {
        UUID referenceId = agreementId.value();
        return new LedgerBatch(List.of(
                entry(agreementId, LedgerAccount.RECEIVABLE, LedgerDirection.DEBIT, amount,
                        LedgerReferenceType.AGREEMENT_ACTIVATED, referenceId, postedAt),
                entry(agreementId, LedgerAccount.REVENUE, LedgerDirection.CREDIT, amount,
                        LedgerReferenceType.AGREEMENT_ACTIVATED, referenceId, postedAt)));
    }

    public static LedgerBatch forPayment(AgreementId agreementId, UUID paymentId, Money amount, Instant postedAt) {
        return new LedgerBatch(List.of(
                entry(agreementId, LedgerAccount.CASH, LedgerDirection.DEBIT, amount,
                        LedgerReferenceType.PAYMENT, paymentId, postedAt),
                entry(agreementId, LedgerAccount.RECEIVABLE, LedgerDirection.CREDIT, amount,
                        LedgerReferenceType.PAYMENT, paymentId, postedAt)));
    }

    public static LedgerBatch forPaymentReversal(AgreementId agreementId, UUID reversalId, Money amount,
            Instant postedAt) {
        return new LedgerBatch(List.of(
                entry(agreementId, LedgerAccount.RECEIVABLE, LedgerDirection.DEBIT, amount,
                        LedgerReferenceType.PAYMENT_REVERSAL, reversalId, postedAt),
                entry(agreementId, LedgerAccount.CASH, LedgerDirection.CREDIT, amount,
                        LedgerReferenceType.PAYMENT_REVERSAL, reversalId, postedAt)));
    }

    private static LedgerEntry entry(AgreementId agreementId, LedgerAccount account, LedgerDirection direction,
            Money amount, LedgerReferenceType referenceType, UUID referenceId, Instant postedAt) {
        return new LedgerEntry(LedgerEntryId.random(), agreementId, account, direction, amount,
                referenceType, referenceId, postedAt);
    }
}
