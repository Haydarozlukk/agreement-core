package com.agreementcore.payment.application;

import com.agreementcore.agreement.application.AgreementRepository;
import com.agreementcore.agreement.domain.Agreement;
import com.agreementcore.agreement.domain.AgreementId;
import com.agreementcore.agreement.domain.AllocationPlan;
import com.agreementcore.payment.domain.ExternalPaymentReference;
import com.agreementcore.payment.domain.Payment;
import com.agreementcore.payment.domain.PaymentId;
import com.agreementcore.shared.application.ApplicationException;
import com.agreementcore.shared.domain.Money;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@Service
public class PaymentApplicationService {
    private final AgreementRepository agreementRepository;
    private final PaymentRepository paymentRepository;
    private final Clock clock;

    public PaymentApplicationService(AgreementRepository agreementRepository,
            PaymentRepository paymentRepository, Clock clock) {
        this.agreementRepository = agreementRepository;
        this.paymentRepository = paymentRepository;
        this.clock = clock;
    }

    @Transactional
    public Payment record(RecordPaymentCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        LocalDate today = LocalDate.now(clock);
        if (command.paymentDate().isAfter(today)) {
            throw new ApplicationException("FUTURE_DATED_PAYMENT",
                    "Payment date must not be in the future");
        }
        AgreementId agreementId = new AgreementId(command.agreementId());
        Agreement agreement = agreementRepository.findById(agreementId)
                .orElseThrow(() -> new ApplicationException("AGREEMENT_NOT_FOUND",
                        "Agreement not found: " + agreementId.value()));
        ExternalPaymentReference reference =
                new ExternalPaymentReference(command.externalPaymentReference());
        if (paymentRepository.existsByExternalPaymentReference(reference)) {
            throw new ApplicationException("DUPLICATE_PAYMENT_REFERENCE",
                    "Payment reference already exists: " + reference.value());
        }

        Money amount = new Money(command.amount(), java.util.Currency.getInstance(command.currency()));
        Instant recordedAt = clock.instant();
        AllocationPlan plan = agreement.allocatePayment(amount, recordedAt);
        Payment payment = Payment.record(PaymentId.random(), agreementId, reference, amount,
                command.paymentDate(), today, recordedAt, plan);
        agreementRepository.save(agreement);
        return paymentRepository.save(payment);
    }

    @Transactional(readOnly = true)
    public PaymentPage list(AgreementId agreementId, int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ApplicationException("INVALID_PAGE_REQUEST",
                    "Page must be non-negative and size must be between 1 and 100");
        }
        if (agreementRepository.findById(agreementId).isEmpty()) {
            throw new ApplicationException("AGREEMENT_NOT_FOUND",
                    "Agreement not found: " + agreementId.value());
        }
        List<Payment> payments = paymentRepository.findByAgreementId(agreementId, page, size);
        return new PaymentPage(payments, page, size, paymentRepository.countByAgreementId(agreementId));
    }

    public record PaymentPage(List<Payment> content, int page, int size, long totalElements) {
        public PaymentPage {
            content = List.copyOf(content);
        }
    }
}
