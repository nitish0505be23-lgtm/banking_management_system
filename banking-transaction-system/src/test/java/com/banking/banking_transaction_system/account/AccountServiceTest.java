package com.banking.banking_transaction_system.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;

import com.banking.banking_transaction_system.account.entity.Account;
import com.banking.banking_transaction_system.account.enums.AccountStatus;
import com.banking.banking_transaction_system.account.enums.AccountType;
import com.banking.banking_transaction_system.account.exception.AccountNotFoundException;
import com.banking.banking_transaction_system.account.repository.AccountRepository;
import com.banking.banking_transaction_system.account.service.AccountNumberGenerator;
import com.banking.banking_transaction_system.account.service.AccountService;
import com.banking.banking_transaction_system.user.entity.UserEntity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AccountServiceTest {

	private AccountRepository accountRepository;
	private AccountNumberGenerator accountNumberGenerator;
	private AccountService accountService;

	@BeforeEach
	void setUp() {
		accountRepository = mock(AccountRepository.class);
		accountNumberGenerator = mock(AccountNumberGenerator.class);
		accountService = new AccountService(accountRepository, accountNumberGenerator);
	}

	@Test
	void createsSavingsAccountWithZeroBalanceAndActiveStatus() {
		UserEntity customer = mock(UserEntity.class);
		when(accountNumberGenerator.generate()).thenReturn("100000000001");
		when(accountRepository.saveAndFlush(any(Account.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		Account created = accountService.createForCustomer(customer);

		assertEquals("100000000001", created.getAccountNumber());
		assertEquals(new BigDecimal("0.00"), created.getBalance());
		assertEquals(AccountType.SAVINGS, created.getAccountType());
		assertEquals(AccountStatus.ACTIVE, created.getStatus());
	}

	@Test
	void assignsDifferentNumbersToDifferentAccounts() {
		UserEntity firstCustomer = mock(UserEntity.class);
		UserEntity secondCustomer = mock(UserEntity.class);
		when(accountNumberGenerator.generate()).thenReturn("100000000001", "100000000002");
		when(accountRepository.saveAndFlush(any(Account.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		Account first = accountService.createForCustomer(firstCustomer);
		Account second = accountService.createForCustomer(secondCustomer);

		assertNotEquals(first.getAccountNumber(), second.getAccountNumber());
	}

	@Test
	void skipsAnAccountNumberAlreadyInUse() {
		UserEntity customer = mock(UserEntity.class);
		when(accountNumberGenerator.generate()).thenReturn("100000000001", "100000000002");
		when(accountRepository.existsByAccountNumber("100000000001")).thenReturn(true);
		when(accountRepository.existsByAccountNumber("100000000002")).thenReturn(false);
		when(accountRepository.saveAndFlush(any(Account.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		Account created = accountService.createForCustomer(customer);

		assertEquals("100000000002", created.getAccountNumber());
	}

	@Test
	void retrievesOnlyTheAuthenticatedCustomersAccount() {
		Long customerId = 42L;
		UserEntity customer = mock(UserEntity.class);
		Account expected = new Account("100000000001", customer);
		when(customer.getId()).thenReturn(customerId);
		when(accountRepository.findAllByCustomer_IdOrderByCreatedAtDescIdDesc(customerId))
				.thenReturn(List.of(expected));

		assertSame(expected, accountService.getForCustomer(customer));
	}

	@Test
	void throwsWhenAuthenticatedCustomerHasNoAccount() {
		Long customerId = 42L;
		UserEntity customer = mock(UserEntity.class);
		when(customer.getId()).thenReturn(customerId);
		when(accountRepository.findAllByCustomer_IdOrderByCreatedAtDescIdDesc(customerId))
				.thenReturn(List.of());

		assertThrows(AccountNotFoundException.class, () -> accountService.getForCustomer(customer));
	}
}
