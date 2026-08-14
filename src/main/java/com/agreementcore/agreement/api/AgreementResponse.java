package com.agreementcore.agreement.api;

import com.agreementcore.agreement.domain.Agreement;
import com.agreementcore.agreement.domain.Installment;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record AgreementResponse(
        UUID id,
        String agreementNumber,
        UUID customerId,
        BigDecimal totalAmount,
        String currency,
        BigDecimal remainingBalance,
        LocalDate agreementDate,
        LocalDate firstDueDate,
        int installmentCount,
        String lifecycleStatus,
        String delinquencyStatus,
        BigDecimal accruedPenalty,
        Instant createdAt,
        Instant activatedAt,
        Instant closedAt,
        Instant cancelledAt,
        String cancellationReason,
        List<InstallmentResponse> installments) {

    static AgreementResponse from(Agreement agreement, LocalDate asOfDate, BigDecimal penaltyDailyRate) {
        return new AgreementResponse(agreement.id().value(), agreement.agreementNumber().value(),
                agreement.customerId().value(), agreement.totalAmount().amount(),
                agreement.totalAmount().currency().getCurrencyCode(),
                agreement.remainingBalance().amount(), agreement.agreementDate(),
                agreement.firstDueDate(), agreement.installmentCount(),
                agreement.lifecycleStatus().name(), agreement.delinquencyStatus(asOfDate).name(),
                agreement.accruedPenalty(asOfDate, penaltyDailyRate).amount(),
                agreement.createdAt(), agreement.activatedAt(), agreement.closedAt(),
                agreement.cancelledAt(), agreement.cancellationReason() == null
                        ? null : agreement.cancellationReason().value(),
                agreement.installments().stream().map(InstallmentResponse::from).toList());
    }

    public record InstallmentResponse(UUID id, int sequenceNumber, LocalDate dueDate,
            BigDecimal amount, BigDecimal paidAmount, BigDecimal remainingAmount, String status) {
        static InstallmentResponse from(Installment installment) {
            return new InstallmentResponse(installment.id().value(), installment.sequenceNumber(),
                    installment.dueDate(), installment.amount().amount(), installment.paidAmount().amount(),
                    installment.remainingAmount().amount(), installment.status().name());
        }
    }
}
