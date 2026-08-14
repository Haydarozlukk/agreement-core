package com.agreementcore.ledger.application;

import com.agreementcore.agreement.domain.AgreementId;
import com.agreementcore.ledger.domain.LedgerBatch;
import com.agreementcore.ledger.domain.LedgerEntry;

import java.util.List;

public interface LedgerRepository {
    void save(LedgerBatch batch);
    List<LedgerEntry> findByAgreementId(AgreementId agreementId, int page, int size);
    long countByAgreementId(AgreementId agreementId);
}
