package com.agreementcore.agreement.infrastructure;

import com.agreementcore.agreement.application.AgreementRepository;
import com.agreementcore.agreement.domain.Agreement;
import com.agreementcore.agreement.domain.AgreementId;
import com.agreementcore.agreement.domain.AgreementNumber;
import com.agreementcore.agreement.domain.CancellationReason;
import com.agreementcore.agreement.domain.Installment;
import com.agreementcore.agreement.domain.InstallmentId;
import com.agreementcore.customer.domain.CustomerId;
import com.agreementcore.shared.domain.Money;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Currency;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
public class AgreementPersistenceAdapter implements AgreementRepository {
    private final SpringDataAgreementRepository repository;

    public AgreementPersistenceAdapter(SpringDataAgreementRepository repository) {
        this.repository = repository;
    }

    @Override
    public Agreement save(Agreement agreement) {
        AgreementJpaEntity entity = repository.findById(agreement.id().value())
                .orElseGet(AgreementJpaEntity::new);
        copyToEntity(agreement, entity);
        return toDomain(repository.save(entity));
    }

    @Override
    public Optional<Agreement> findById(AgreementId id) {
        return repository.findById(id.value()).map(this::toDomain);
    }

    @Override
    public boolean existsByAgreementNumber(AgreementNumber agreementNumber) {
        return repository.existsByAgreementNumber(agreementNumber.value());
    }

    @Override
    public List<Agreement> findByCustomerId(CustomerId customerId) {
        return repository.findByCustomerIdOrderByCreatedAtDesc(customerId.value()).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public List<Agreement> findAll(int page, int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return repository.findAllByOrderByCreatedAtDesc(pageable).getContent().stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public long countAll() {
        return repository.count();
    }

    private void copyToEntity(Agreement source, AgreementJpaEntity target) {
        target.id = source.id().value();
        target.agreementNumber = source.agreementNumber().value();
        target.customerId = source.customerId().value();
        target.totalAmount = source.totalAmount().amount();
        target.currency = source.totalAmount().currency().getCurrencyCode();
        target.agreementDate = source.agreementDate();
        target.firstDueDate = source.firstDueDate();
        target.installmentCount = source.installmentCount();
        target.lifecycleStatus = source.lifecycleStatus();
        target.createdAt = source.createdAt();
        target.activatedAt = source.activatedAt();
        target.closedAt = source.closedAt();
        target.cancelledAt = source.cancelledAt();
        target.cancellationReason = source.cancellationReason() == null
                ? null : source.cancellationReason().value();

        Map<UUID, InstallmentJpaEntity> existing = new HashMap<>();
        for (InstallmentJpaEntity installment : target.installments) existing.put(installment.id, installment);
        target.installments.removeIf(item -> source.installments().stream()
                .noneMatch(domainItem -> domainItem.id().value().equals(item.id)));
        for (Installment installment : source.installments()) {
            InstallmentJpaEntity child = existing.get(installment.id().value());
            if (child == null) {
                child = new InstallmentJpaEntity();
                target.installments.add(child);
            }
            child.id = installment.id().value();
            child.agreement = target;
            child.sequenceNumber = installment.sequenceNumber();
            child.dueDate = installment.dueDate();
            child.amount = installment.amount().amount();
            child.paidAmount = installment.paidAmount().amount();
        }
    }

    private Agreement toDomain(AgreementJpaEntity entity) {
        Currency currency = Currency.getInstance(entity.currency);
        List<Installment> installments = new ArrayList<>();
        for (InstallmentJpaEntity item : entity.installments) {
            installments.add(Installment.restore(new InstallmentId(item.id), item.sequenceNumber,
                    item.dueDate, new Money(item.amount, currency), new Money(item.paidAmount, currency)));
        }
        return Agreement.restore(new AgreementId(entity.id), new AgreementNumber(entity.agreementNumber),
                new CustomerId(entity.customerId), new Money(entity.totalAmount, currency),
                entity.agreementDate, entity.firstDueDate, entity.installmentCount, entity.createdAt,
                entity.lifecycleStatus, entity.activatedAt, entity.closedAt, entity.cancelledAt,
                entity.cancellationReason == null ? null : new CancellationReason(entity.cancellationReason),
                installments);
    }
}
