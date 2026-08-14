package com.agreementcore.agreement.application;

import com.agreementcore.agreement.domain.Agreement;
import com.agreementcore.agreement.domain.AgreementId;
import com.agreementcore.agreement.domain.AgreementNumber;
import com.agreementcore.customer.domain.CustomerId;

import java.util.List;
import java.util.Optional;

public interface AgreementRepository {
    Agreement save(Agreement agreement);
    Optional<Agreement> findById(AgreementId id);
    boolean existsByAgreementNumber(AgreementNumber agreementNumber);
    List<Agreement> findByCustomerId(CustomerId customerId);
    List<Agreement> findAll(int page, int size);
    long countAll();
}
