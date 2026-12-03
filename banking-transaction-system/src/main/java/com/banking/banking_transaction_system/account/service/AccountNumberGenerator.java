package com.banking.banking_transaction_system.account.service;

import jakarta.persistence.EntityManager;

import org.springframework.stereotype.Component;

@Component
public class AccountNumberGenerator {

	private static final String NEXT_ACCOUNT_NUMBER_SQL = "SELECT nextval('account_number_seq')";

	private final EntityManager entityManager;

	public AccountNumberGenerator(EntityManager entityManager) {
		this.entityManager = entityManager;
	}

	public String generate() {
		Number sequenceValue = (Number) entityManager.createNativeQuery(NEXT_ACCOUNT_NUMBER_SQL).getSingleResult();
		return Long.toString(sequenceValue.longValue());
	}
}
