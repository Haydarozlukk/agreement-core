package com.agreementcore.customer.domain;

import com.agreementcore.shared.domain.DomainException;

import java.time.Instant;
import java.util.Objects;

public final class Customer {
    private final CustomerId id;
    private final String customerNumber;
    private final String name;
    private final String email;
    private final Instant createdAt;
    private CustomerStatus status;

    private Customer(CustomerId id, String customerNumber, String name, String email, Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.customerNumber = requireText(customerNumber, "customer number");
        this.name = requireText(name, "name");
        this.email = requireText(email, "email");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.status = CustomerStatus.ACTIVE;
    }

    public static Customer create(CustomerId id, String customerNumber, String name, String email, Instant createdAt) {
        return new Customer(id, customerNumber, name, email, createdAt);
    }

    public static Customer restore(CustomerId id, String customerNumber, String name, String email,
            CustomerStatus status, Instant createdAt) {
        Customer customer = new Customer(id, customerNumber, name, email, createdAt);
        customer.status = Objects.requireNonNull(status, "status must not be null");
        return customer;
    }

    public void deactivate() { status = CustomerStatus.INACTIVE; }

    public CustomerId id() { return id; }
    public String customerNumber() { return customerNumber; }
    public String name() { return name; }
    public String email() { return email; }
    public Instant createdAt() { return createdAt; }
    public CustomerStatus status() { return status; }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new DomainException("INVALID_CUSTOMER", field + " must not be blank");
        }
        return value.strip();
    }
}
