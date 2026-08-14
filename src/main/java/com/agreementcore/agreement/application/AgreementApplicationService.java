package com.agreementcore.agreement.application;

import com.agreementcore.agreement.domain.Agreement;
import com.agreementcore.agreement.domain.AgreementId;
import com.agreementcore.agreement.domain.AgreementNumber;
import com.agreementcore.agreement.domain.CancellationReason;
import com.agreementcore.customer.application.CustomerRepository;
import com.agreementcore.customer.domain.CustomerId;
import com.agreementcore.ledger.application.LedgerRepository;
import com.agreementcore.ledger.domain.LedgerBatch;
import com.agreementcore.shared.application.ApplicationException;
import com.agreementcore.shared.domain.Money;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Objects;

@Service
public class AgreementApplicationService {
    private final AgreementRepository agreementRepository;
    private final CustomerRepository customerRepository;
    private final LedgerRepository ledgerRepository;
    private final Clock clock;

    public AgreementApplicationService(AgreementRepository agreementRepository,
            CustomerRepository customerRepository, LedgerRepository ledgerRepository, Clock clock) {
        this.agreementRepository = agreementRepository;
        this.customerRepository = customerRepository;
        this.ledgerRepository = ledgerRepository;
        this.clock = clock;
    }

    @Transactional
    public Agreement createDraft(CreateDraftAgreementCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        CustomerId customerId = new CustomerId(command.customerId());
        if (customerRepository.findById(customerId).isEmpty()) {
            throw new ApplicationException("CUSTOMER_NOT_FOUND",
                    "Customer not found: " + customerId.value());
        }
        AgreementNumber agreementNumber = new AgreementNumber(command.agreementNumber());
        if (agreementRepository.existsByAgreementNumber(agreementNumber)) {
            throw new ApplicationException("AGREEMENT_NUMBER_ALREADY_EXISTS",
                    "Agreement number already exists: " + agreementNumber.value());
        }
        Agreement agreement = Agreement.draft(AgreementId.random(), agreementNumber, customerId,
                new Money(command.totalAmount(), java.util.Currency.getInstance(command.currency())),
                command.agreementDate(), command.firstDueDate(), command.installmentCount(), clock.instant());
        return agreementRepository.save(agreement);
    }

    @Transactional
    public Agreement generateSchedule(AgreementId id) {
        Agreement agreement = getRequired(id);
        agreement.generateInstallmentSchedule();
        return agreementRepository.save(agreement);
    }

    @Transactional
    public Agreement activate(AgreementId id) {
        Agreement agreement = getRequired(id);
        agreement.activate(clock.instant());
        Agreement saved = agreementRepository.save(agreement);
        ledgerRepository.save(LedgerBatch.forAgreementActivation(saved.id(), saved.totalAmount(), clock.instant()));
        return saved;
    }

    @Transactional
    public Agreement cancel(AgreementId id, String reason) {
        Agreement agreement = getRequired(id);
        agreement.cancel(new CancellationReason(reason), clock.instant());
        return agreementRepository.save(agreement);
    }

    @Transactional(readOnly = true)
    public Agreement get(AgreementId id) {
        return getRequired(id);
    }

    @Transactional(readOnly = true)
    public List<Agreement> listByCustomer(CustomerId customerId) {
        if (customerRepository.findById(customerId).isEmpty()) {
            throw new ApplicationException("CUSTOMER_NOT_FOUND",
                    "Customer not found: " + customerId.value());
        }
        return agreementRepository.findByCustomerId(customerId);
    }

    @Transactional(readOnly = true)
    public AgreementPage list(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ApplicationException("INVALID_PAGE_REQUEST",
                    "Page must be non-negative and size must be between 1 and 100");
        }
        List<Agreement> agreements = agreementRepository.findAll(page, size);
        return new AgreementPage(agreements, page, size, agreementRepository.countAll());
    }

    public record AgreementPage(List<Agreement> content, int page, int size, long totalElements) {
        public AgreementPage {
            content = List.copyOf(content);
        }
    }

    private Agreement getRequired(AgreementId id) {
        return agreementRepository.findById(id)
                .orElseThrow(() -> new ApplicationException("AGREEMENT_NOT_FOUND",
                        "Agreement not found: " + id.value()));
    }
}
