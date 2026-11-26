package com.banking.banking_transaction_system.account;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.banking.banking_transaction_system.account.dto.AccountTransactionResponseDTO;
import com.banking.banking_transaction_system.user.UserEntity;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BankingTransactionService {

	private final AccountRepository accountRepository;
	private final AccountTransactionRepository transactionRepository;
	private final AccountService accountService;

	public BankingTransactionService(
			AccountRepository accountRepository,
			AccountTransactionRepository transactionRepository,
			AccountService accountService) {
		this.accountRepository = accountRepository;
		this.transactionRepository = transactionRepository;
		this.accountService = accountService;
	}

	@Transactional
	public AccountTransactionResponseDTO deposit(UserEntity customer, Long accountId, BigDecimal amount) {
		Account account = lockOwnedAccount(accountId, customer.getId());
		ensureActive(account);
		validateAmount(amount);
		account.credit(amount);
		AccountTransaction transaction = transactionRepository.saveAndFlush(
				new AccountTransaction(AccountTransactionType.DEPOSIT, null, account, amount));
		return AccountTransactionResponseDTO.from(transaction, account);
	}

	@Transactional
	public AccountTransactionResponseDTO withdraw(UserEntity customer, Long accountId, BigDecimal amount) {
		Account account = lockOwnedAccount(accountId, customer.getId());
		ensureActive(account);
		validateAmount(amount);
		account.debit(amount);
		AccountTransaction transaction = transactionRepository.saveAndFlush(
				new AccountTransaction(AccountTransactionType.WITHDRAWAL, account, null, amount));
		return AccountTransactionResponseDTO.from(transaction, account);
	}

	@Transactional
	public AccountTransactionResponseDTO transfer(
			UserEntity customer,
			Long sourceAccountId,
			String destinationAccountNumber,
			BigDecimal amount) {
		Long customerId = customer.getId();
		Long sourceId = accountRepository.findIdByIdAndCustomer_Id(sourceAccountId, customerId)
				.orElseThrow(AccountNotFoundException::new);
		Long destinationId = accountRepository.findIdByAccountNumber(destinationAccountNumber)
				.orElseThrow(AccountNotFoundException::new);
		if (sourceId.equals(destinationId)) {
			throw new InvalidBankingOperationException("Choose a different destination account.");
		}

		List<Long> lockOrder = sourceId < destinationId
				? List.of(sourceId, destinationId)
				: List.of(destinationId, sourceId);
		Map<Long, Account> lockedAccounts = accountRepository.findAllByIdForUpdate(lockOrder).stream()
				.collect(Collectors.toMap(Account::getId, Function.identity()));
		Account source = lockedAccounts.get(sourceId);
		Account destination = lockedAccounts.get(destinationId);
		if (source == null || destination == null) {
			throw new AccountNotFoundException();
		}

		ensureActive(source);
		ensureActive(destination);
		validateAmount(amount);
		source.debit(amount);
		destination.credit(amount);
		AccountTransaction transaction = transactionRepository.saveAndFlush(
				new AccountTransaction(AccountTransactionType.TRANSFER, source, destination, amount));
		return AccountTransactionResponseDTO.from(transaction, source);
	}

	@Transactional(readOnly = true)
	public List<AccountTransactionResponseDTO> history(UserEntity customer, Long accountId) {
		Account account = accountService.getForCustomer(customer, accountId);
		return transactionRepository.findByFromAccount_IdOrToAccount_IdOrderByCreatedAtDesc(accountId, accountId)
				.stream()
				.map(transaction -> AccountTransactionResponseDTO.from(transaction, account))
				.toList();
	}

	private Account lockOwnedAccount(Long accountId, Long customerId) {
		return accountRepository.findByIdAndCustomer_IdForUpdate(accountId, customerId)
				.orElseThrow(AccountNotFoundException::new);
	}

	private void ensureActive(Account account) {
		if (account.getStatus() != AccountStatus.ACTIVE) {
			throw new InvalidBankingOperationException("This account is not active.");
		}
	}

	private void validateAmount(BigDecimal amount) {
		if (amount == null || amount.signum() <= 0 || amount.scale() > 2
				|| amount.precision() - amount.scale() > 17) {
			throw new InvalidBankingOperationException("Enter an amount greater than zero with at most two decimals.");
		}
	}
}
