package com.agreementcore.ledger.infrastructure;

import com.agreementcore.agreement.domain.AgreementId;
import com.agreementcore.ledger.application.LedgerRepository;
import com.agreementcore.ledger.domain.LedgerBatch;
import com.agreementcore.ledger.domain.LedgerEntry;
import com.agreementcore.ledger.domain.LedgerEntryId;
import com.agreementcore.shared.domain.Money;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.Currency;
import java.util.List;

@Repository
public class LedgerPersistenceAdapter implements LedgerRepository {
    private final SpringDataLedgerRepository repository;

    public LedgerPersistenceAdapter(SpringDataLedgerRepository repository) {
        this.repository = repository;
    }

    @Override
    public void save(LedgerBatch batch) {
        for (LedgerEntry entry : batch.entries()) {
            LedgerEntryJpaEntity entity = new LedgerEntryJpaEntity();
            entity.id = entry.id().value();
            entity.agreementId = entry.agreementId().value();
            entity.account = entry.account();
            entity.direction = entry.direction();
            entity.amount = entry.amount().amount();
            entity.currency = entry.amount().currency().getCurrencyCode();
            entity.referenceType = entry.referenceType();
            entity.referenceId = entry.referenceId();
            entity.postedAt = entry.postedAt();
            repository.save(entity);
        }
    }

    @Override
    public List<LedgerEntry> findByAgreementId(AgreementId agreementId, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "postedAt"));
        return repository.findByAgreementIdOrderByPostedAtDesc(agreementId.value(), pageable)
                .getContent().stream().map(this::toDomain).toList();
    }

    @Override
    public long countByAgreementId(AgreementId agreementId) {
        return repository.countByAgreementId(agreementId.value());
    }

    private LedgerEntry toDomain(LedgerEntryJpaEntity entity) {
        Currency currency = Currency.getInstance(entity.currency);
        return new LedgerEntry(new LedgerEntryId(entity.id), new AgreementId(entity.agreementId),
                entity.account, entity.direction, new Money(entity.amount, currency),
                entity.referenceType, entity.referenceId, entity.postedAt);
    }
}
