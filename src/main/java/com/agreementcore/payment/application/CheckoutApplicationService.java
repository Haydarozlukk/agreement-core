package com.agreementcore.payment.application;

import com.agreementcore.agreement.application.AgreementRepository;
import com.agreementcore.agreement.domain.Agreement;
import com.agreementcore.agreement.domain.AgreementId;
import com.agreementcore.shared.application.ApplicationException;
import com.agreementcore.shared.domain.Money;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Currency;
import java.util.Objects;

@Service
public class CheckoutApplicationService {
    private final AgreementRepository agreementRepository;
    private final CheckoutGateway checkoutGateway;

    public CheckoutApplicationService(AgreementRepository agreementRepository, CheckoutGateway checkoutGateway) {
        this.agreementRepository = agreementRepository;
        this.checkoutGateway = checkoutGateway;
    }

    @Transactional(readOnly = true)
    public CheckoutGateway.CheckoutSession createSession(CreateCheckoutSessionCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        AgreementId agreementId = new AgreementId(command.agreementId());
        Agreement agreement = agreementRepository.findById(agreementId)
                .orElseThrow(() -> new ApplicationException("AGREEMENT_NOT_FOUND",
                        "Agreement not found: " + agreementId.value()));
        Money amount = new Money(command.amount(), Currency.getInstance(command.currency()));
        if (amount.isGreaterThan(agreement.remainingBalance())) {
            throw new ApplicationException("PAYMENT_EXCEEDS_REMAINING_BALANCE",
                    "Checkout amount exceeds remaining agreement balance");
        }
        return checkoutGateway.createSession(agreementId, amount);
    }
}
