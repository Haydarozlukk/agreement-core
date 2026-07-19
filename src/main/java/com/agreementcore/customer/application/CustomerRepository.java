package com.agreementcore.customer.application;

import com.agreementcore.customer.domain.Customer;
import com.agreementcore.customer.domain.CustomerId;

import java.util.Optional;

public interface CustomerRepository {
    Customer save(Customer customer);
    Optional<Customer> findById(CustomerId id);
    boolean existsByCustomerNumber(String customerNumber);
}
