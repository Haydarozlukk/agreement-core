package com.agreementcore.agreement.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record CreateDraftAgreementCommand(String agreementNumber, UUID customerId,
        BigDecimal totalAmount, String currency, LocalDate agreementDate,
        LocalDate firstDueDate, int installmentCount) {
}
