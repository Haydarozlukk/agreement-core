package com.agreementcore.agreement.api;

import com.agreementcore.agreement.application.AgreementApplicationService;
import com.agreementcore.agreement.application.CreateDraftAgreementCommand;
import com.agreementcore.agreement.domain.Agreement;
import com.agreementcore.agreement.domain.AgreementId;
import com.agreementcore.customer.domain.CustomerId;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class AgreementController {
    private final AgreementApplicationService service;
    private final Clock clock;

    public AgreementController(AgreementApplicationService service, Clock clock) {
        this.service = service;
        this.clock = clock;
    }

    @PostMapping("/agreements")
    public ResponseEntity<AgreementResponse> createDraft(
            @Valid @RequestBody CreateDraftAgreementRequest request) {
        Agreement agreement = service.createDraft(new CreateDraftAgreementCommand(
                request.agreementNumber(), request.customerId(), request.totalAmount(),
                request.currency(), request.agreementDate(), request.firstDueDate(),
                request.installmentCount()));
        return ResponseEntity.created(URI.create("/api/agreements/" + agreement.id().value()))
                .body(response(agreement));
    }

    @PostMapping("/agreements/{id}/installment-schedule")
    public AgreementResponse generateSchedule(@PathVariable UUID id) {
        return response(service.generateSchedule(new AgreementId(id)));
    }

    @PostMapping("/agreements/{id}/activate")
    public AgreementResponse activate(@PathVariable UUID id) {
        return response(service.activate(new AgreementId(id)));
    }

    @PostMapping("/agreements/{id}/cancel")
    public AgreementResponse cancel(@PathVariable UUID id,
            @Valid @RequestBody CancelAgreementRequest request) {
        return response(service.cancel(new AgreementId(id), request.reason()));
    }

    @GetMapping("/agreements/{id}")
    public AgreementResponse get(@PathVariable UUID id) {
        return response(service.get(new AgreementId(id)));
    }

    @GetMapping("/agreements/{id}/installments")
    public List<AgreementResponse.InstallmentResponse> installments(@PathVariable UUID id) {
        return response(service.get(new AgreementId(id))).installments();
    }

    @GetMapping("/customers/{customerId}/agreements")
    public List<AgreementResponse> listByCustomer(@PathVariable UUID customerId) {
        return service.listByCustomer(new CustomerId(customerId)).stream().map(this::response).toList();
    }

    @GetMapping("/agreements")
    public AgreementPageResponse list(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        AgreementApplicationService.AgreementPage result = service.list(page, size);
        return new AgreementPageResponse(result.content().stream().map(this::response).toList(),
                result.page(), result.size(), result.totalElements());
    }

    public record AgreementPageResponse(List<AgreementResponse> content, int page, int size, long totalElements) {
    }

    private AgreementResponse response(Agreement agreement) {
        return AgreementResponse.from(agreement, LocalDate.now(clock));
    }

    public record CreateDraftAgreementRequest(
            @NotBlank @Size(max = 50) String agreementNumber,
            @NotNull UUID customerId,
            @NotNull @DecimalMin(value = "0.01") @Digits(integer = 17, fraction = 2) BigDecimal totalAmount,
            @NotBlank @Pattern(regexp = "TRY|USD|EUR") String currency,
            @NotNull LocalDate agreementDate,
            @NotNull LocalDate firstDueDate,
            @Min(1) @Max(120) int installmentCount) {
    }

    public record CancelAgreementRequest(@NotBlank @Size(max = 500) String reason) {
    }
}
