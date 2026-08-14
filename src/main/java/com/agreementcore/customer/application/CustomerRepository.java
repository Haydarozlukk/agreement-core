package com.agreementcore.customer.application;

import com.agreementcore.customer.domain.Customer;
import com.agreementcore.customer.domain.CustomerId;

import java.util.List;
import java.util.Optional;

public interface CustomerRepository {
    Customer save(Customer customer);
    Optional<Customer> findById(CustomerId id);
    boolean existsByCustomerNumber(String customerNumber);
    List<Customer> search(String query, int page, int size);
    long countSearch(String query);
}
