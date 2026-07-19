package com.agreementcore.payment.api;

import com.agreementcore.agreement.domain.AgreementId;
import com.agreementcore.payment.application.PaymentApplicationService;
import com.agreementcore.payment.application.RecordPaymentCommand;
import com.agreementcore.payment.domain.Payment;
import com.agreementcore.payment.domain.PaymentAllocation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/agreements/{agreementId}/payments")
public class PaymentController {
    private final PaymentApplicationService service;

    public PaymentController(PaymentApplicationService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<PaymentResponse> record(@PathVariable UUID agreementId,
            @Valid @RequestBody RecordPaymentRequest request) {
        Payment payment = service.record(new RecordPaymentCommand(agreementId,
                request.externalPaymentReference(), request.amount(), request.currency(),
                request.paymentDate()));
        return ResponseEntity.created(URI.create("/api/agreements/" + agreementId
                        + "/payments/" + payment.id().value()))
                .body(PaymentResponse.from(payment));
    }

    @GetMapping
    public PaymentPageResponse list(@PathVariable UUID agreementId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PaymentApplicationService.PaymentPage result =
                service.list(new AgreementId(agreementId), page, size);
        return new PaymentPageResponse(result.content().stream().map(PaymentResponse::from).toList(),
                result.page(), result.size(), result.totalElements());
    }

    public record RecordPaymentRequest(
            @NotBlank @Size(max = 100) String externalPaymentReference,
            @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal amount,
            @NotBlank @Pattern(regexp = "TRY|USD|EUR") String currency,
            @NotNull LocalDate paymentDate) {
    }

    public record PaymentPageResponse(List<PaymentResponse> content, int page, int size,
            long totalElements) {
    }

    public record PaymentResponse(UUID id, UUID agreementId, String externalPaymentReference,
            BigDecimal amount, String currency, LocalDate paymentDate, Instant recordedAt,
            List<AllocationResponse> allocations) {
        static PaymentResponse from(Payment payment) {
            return new PaymentResponse(payment.id().value(), payment.agreementId().value(),
                    payment.externalPaymentReference().value(), payment.amount().amount(),
                    payment.amount().currency().getCurrencyCode(), payment.paymentDate(),
                    payment.recordedAt(), payment.allocations().stream().map(AllocationResponse::from).toList());
        }
    }

    public record AllocationResponse(UUID id, UUID installmentId, BigDecimal amount) {
        static AllocationResponse from(PaymentAllocation allocation) {
            return new AllocationResponse(allocation.id().value(),
                    allocation.installmentId().value(), allocation.amount().amount());
        }
    }
}
