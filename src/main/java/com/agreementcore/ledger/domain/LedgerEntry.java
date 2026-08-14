package com.agreementcore.ledger.domain;

import com.agreementcore.agreement.domain.AgreementId;
import com.agreementcore.shared.domain.DomainException;
import com.agreementcore.shared.domain.Money;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record LedgerEntry(
        LedgerEntryId id,
        AgreementId agreementId,
        LedgerAccount account,
        LedgerDirection direction,
        Money amount,
        LedgerReferenceType referenceType,
        UUID referenceId,
        Instant postedAt) {

    public LedgerEntry {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(agreementId, "agreementId must not be null");
        Objects.requireNonNull(account, "account must not be null");
        Objects.requireNonNull(direction, "direction must not be null");
        Objects.requireNonNull(amount, "amount must not be null");
        if (!amount.isPositive()) {
            throw new DomainException("INVALID_LEDGER_ENTRY_AMOUNT", "Ledger entry amount must be positive");
        }
        Objects.requireNonNull(referenceType, "referenceType must not be null");
        Objects.requireNonNull(referenceId, "referenceId must not be null");
        Objects.requireNonNull(postedAt, "postedAt must not be null");
    }
}
