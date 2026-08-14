package com.agreementcore.customer.api;

import com.agreementcore.customer.application.CreateCustomerCommand;
import com.agreementcore.customer.application.CustomerApplicationService;
import com.agreementcore.customer.domain.Customer;
import com.agreementcore.customer.domain.CustomerId;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {
    private final CustomerApplicationService service;

    public CustomerController(CustomerApplicationService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<CustomerResponse> create(@Valid @RequestBody CreateCustomerRequest request) {
        Customer customer = service.create(new CreateCustomerCommand(
                request.customerNumber(), request.name(), request.email()));
        return ResponseEntity.created(URI.create("/api/customers/" + customer.id().value()))
                .body(CustomerResponse.from(customer));
    }

    @GetMapping("/{id}")
    public CustomerResponse get(@PathVariable UUID id) {
        return CustomerResponse.from(service.get(new CustomerId(id)));
    }

    @GetMapping
    public CustomerPageResponse list(@RequestParam(required = false) String query,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        CustomerApplicationService.CustomerPage result = service.list(query, page, size);
        return new CustomerPageResponse(result.content().stream().map(CustomerResponse::from).toList(),
                result.page(), result.size(), result.totalElements());
    }

    public record CustomerPageResponse(List<CustomerResponse> content, int page, int size, long totalElements) {
    }

    public record CreateCustomerRequest(
            @NotBlank @Size(max = 50) String customerNumber,
            @NotBlank @Size(max = 200) String name,
            @NotBlank @Email @Size(max = 320) String email) {
    }

    public record CustomerResponse(UUID id, String customerNumber, String name, String email,
            String status, Instant createdAt) {
        static CustomerResponse from(Customer customer) {
            return new CustomerResponse(customer.id().value(), customer.customerNumber(),
                    customer.name(), customer.email(), customer.status().name(), customer.createdAt());
        }
    }
}
