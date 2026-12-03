package com.banking.banking_transaction_system.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.Mockito.when;

import com.banking.banking_transaction_system.account.service.AccountNumberGenerator;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AccountNumberGeneratorTest {

	@Mock
	private EntityManager entityManager;

	@Mock
	private Query query;

	@InjectMocks
	private AccountNumberGenerator generator;

	@Test
	void generatesDistinctAccountNumbersFromPostgresSequence() {
		when(entityManager.createNativeQuery("SELECT nextval('account_number_seq')")).thenReturn(query);
		when(query.getSingleResult()).thenReturn(100000000001L, 100000000002L);

		String first = generator.generate();
		String second = generator.generate();

		assertEquals("100000000001", first);
		assertNotEquals(first, second);
	}
}
