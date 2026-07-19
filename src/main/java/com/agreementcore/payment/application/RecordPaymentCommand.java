package com.agreementcore.payment.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record RecordPaymentCommand(UUID agreementId, String externalPaymentReference,
        BigDecimal amount, String currency, LocalDate paymentDate) {
}
