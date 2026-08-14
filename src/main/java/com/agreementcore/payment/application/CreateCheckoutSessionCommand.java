package com.agreementcore.payment.application;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateCheckoutSessionCommand(UUID agreementId, BigDecimal amount, String currency) {
}
