package com.agreementcore.ledger.application;

import com.agreementcore.agreement.application.AgreementRepository;
import com.agreementcore.agreement.domain.AgreementId;
import com.agreementcore.ledger.domain.LedgerEntry;
import com.agreementcore.shared.application.ApplicationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class LedgerApplicationService {
    private final LedgerRepository ledgerRepository;
    private final AgreementRepository agreementRepository;

    public LedgerApplicationService(LedgerRepository ledgerRepository, AgreementRepository agreementRepository) {
        this.ledgerRepository = ledgerRepository;
        this.agreementRepository = agreementRepository;
    }

    @Transactional(readOnly = true)
    public LedgerPage list(AgreementId agreementId, int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ApplicationException("INVALID_PAGE_REQUEST",
                    "Page must be non-negative and size must be between 1 and 100");
        }
        if (agreementRepository.findById(agreementId).isEmpty()) {
            throw new ApplicationException("AGREEMENT_NOT_FOUND",
                    "Agreement not found: " + agreementId.value());
        }
        List<LedgerEntry> entries = ledgerRepository.findByAgreementId(agreementId, page, size);
        return new LedgerPage(entries, page, size, ledgerRepository.countByAgreementId(agreementId));
    }

    public record LedgerPage(List<LedgerEntry> content, int page, int size, long totalElements) {
        public LedgerPage {
            content = List.copyOf(content);
        }
    }
}
