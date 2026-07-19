package com.agreementcore.customer.infrastructure;

import com.agreementcore.customer.application.CustomerRepository;
import com.agreementcore.customer.domain.Customer;
import com.agreementcore.customer.domain.CustomerId;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class CustomerPersistenceAdapter implements CustomerRepository {
    private final SpringDataCustomerRepository repository;

    public CustomerPersistenceAdapter(SpringDataCustomerRepository repository) {
        this.repository = repository;
    }

    @Override
    public Customer save(Customer customer) {
        CustomerJpaEntity entity = repository.findById(customer.id().value())
                .orElseGet(CustomerJpaEntity::new);
        entity.id = customer.id().value();
        entity.customerNumber = customer.customerNumber();
        entity.name = customer.name();
        entity.email = customer.email();
        entity.status = customer.status();
        entity.createdAt = customer.createdAt();
        return toDomain(repository.save(entity));
    }

    @Override
    public Optional<Customer> findById(CustomerId id) {
        return repository.findById(id.value()).map(this::toDomain);
    }

    @Override
    public boolean existsByCustomerNumber(String customerNumber) {
        return repository.existsByCustomerNumber(customerNumber);
    }

    private Customer toDomain(CustomerJpaEntity entity) {
        return Customer.restore(new CustomerId(entity.id), entity.customerNumber, entity.name,
                entity.email, entity.status, entity.createdAt);
    }
}
