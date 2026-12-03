package com.banking.banking_transaction_system.account.service;

import java.math.BigDecimal;
import java.util.List;

import com.banking.banking_transaction_system.account.entity.Account;
import com.banking.banking_transaction_system.account.enums.AccountType;
import com.banking.banking_transaction_system.account.exception.AccountNotFoundException;
import com.banking.banking_transaction_system.account.repository.AccountRepository;
import com.banking.banking_transaction_system.user.entity.UserEntity;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {

	private final AccountRepository accountRepository;
	private final AccountNumberGenerator accountNumberGenerator;

	public AccountService(AccountRepository accountRepository, AccountNumberGenerator accountNumberGenerator) {
		this.accountRepository = accountRepository;
		this.accountNumberGenerator = accountNumberGenerator;
	}

	@Transactional
	public Account createForCustomer(UserEntity customer) {
		return createForCustomer(customer, AccountType.SAVINGS);
	}

	@Transactional
	public Account createForCustomer(UserEntity customer, AccountType accountType) {
		String accountNumber = accountNumberGenerator.generate();
		while (accountRepository.existsByAccountNumber(accountNumber)) {
			accountNumber = accountNumberGenerator.generate();
		}
		Account account = new Account(accountNumber, customer, accountType);
		return accountRepository.saveAndFlush(account);
	}

	@Transactional(readOnly = true)
	public Account getForCustomer(UserEntity customer) {
		return getAccountsForCustomer(customer).stream()
				.findFirst()
				.orElseThrow(AccountNotFoundException::new);
	}

	@Transactional(readOnly = true)
	public Account getForCustomer(UserEntity customer, Long accountId) {
		return accountRepository.findByIdAndCustomer_Id(accountId, customer.getId())
				.orElseThrow(AccountNotFoundException::new);
	}

	@Transactional(readOnly = true)
	public List<Account> getAccountsForCustomer(UserEntity customer) {
		return accountRepository.findAllByCustomer_IdOrderByCreatedAtDescIdDesc(customer.getId());
	}

	@Transactional(readOnly = true)
	public BigDecimal getBalanceForCustomer(UserEntity customer) {
		return getForCustomer(customer).getBalance();
	}
}
