package com.agreementcore.customer.application;

public record CreateCustomerCommand(String customerNumber, String name, String email) {
}
