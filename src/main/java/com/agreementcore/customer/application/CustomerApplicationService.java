package com.agreementcore.customer.application;

import com.agreementcore.customer.domain.Customer;
import com.agreementcore.customer.domain.CustomerId;
import com.agreementcore.shared.application.ApplicationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Objects;

@Service
public class CustomerApplicationService {
    private final CustomerRepository customerRepository;
    private final Clock clock;

    public CustomerApplicationService(CustomerRepository customerRepository, Clock clock) {
        this.customerRepository = customerRepository;
        this.clock = clock;
    }

    @Transactional
    public Customer create(CreateCustomerCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        if (customerRepository.existsByCustomerNumber(command.customerNumber())) {
            throw new ApplicationException("CUSTOMER_NUMBER_ALREADY_EXISTS",
                    "Customer number already exists: " + command.customerNumber());
        }
        Customer customer = Customer.create(CustomerId.random(), command.customerNumber(),
                command.name(), command.email(), clock.instant());
        return customerRepository.save(customer);
    }

    @Transactional(readOnly = true)
    public Customer get(CustomerId id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ApplicationException("CUSTOMER_NOT_FOUND",
                        "Customer not found: " + id.value()));
    }

    @Transactional(readOnly = true)
    public CustomerPage list(String query, int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ApplicationException("INVALID_PAGE_REQUEST",
                    "Page must be non-negative and size must be between 1 and 100");
        }
        String normalizedQuery = (query == null || query.isBlank()) ? null : query.strip();
        List<Customer> customers = customerRepository.search(normalizedQuery, page, size);
        return new CustomerPage(customers, page, size, customerRepository.countSearch(normalizedQuery));
    }

    public record CustomerPage(List<Customer> content, int page, int size, long totalElements) {
        public CustomerPage {
            content = List.copyOf(content);
        }
    }
}
