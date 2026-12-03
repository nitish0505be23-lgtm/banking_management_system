package com.banking.banking_transaction_system.transaction.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.banking.banking_transaction_system.account.entity.Account;
import com.banking.banking_transaction_system.account.enums.AccountStatus;
import com.banking.banking_transaction_system.account.exception.AccountNotFoundException;
import com.banking.banking_transaction_system.account.repository.AccountRepository;
import com.banking.banking_transaction_system.account.service.AccountService;
import com.banking.banking_transaction_system.logging.AccountNumberMasker;
import com.banking.banking_transaction_system.transaction.dto.AccountTransactionResponseDTO;
import com.banking.banking_transaction_system.transaction.entity.AccountTransaction;
import com.banking.banking_transaction_system.transaction.entity.TransactionAudit;
import com.banking.banking_transaction_system.transaction.enums.AccountTransactionType;
import com.banking.banking_transaction_system.transaction.exception.DuplicateTransactionException;
import com.banking.banking_transaction_system.transaction.exception.InvalidBankingOperationException;
import com.banking.banking_transaction_system.transaction.repository.AccountTransactionRepository;
import com.banking.banking_transaction_system.transaction.repository.TransactionAuditRepository;
import com.banking.banking_transaction_system.user.entity.UserEntity;

import org.hibernate.exception.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BankingTransactionService {

	private static final Logger LOGGER = LoggerFactory.getLogger(BankingTransactionService.class);

	private final AccountRepository accountRepository;
	private final AccountTransactionRepository transactionRepository;
	private final TransactionAuditRepository auditRepository;
	private final TransactionFailureRecorder failureRecorder;
	private final AccountService accountService;
	private final InFlightTransactionCounter inFlightTransactionCounter;

	public BankingTransactionService(
			AccountRepository accountRepository,
			AccountTransactionRepository transactionRepository,
			TransactionAuditRepository auditRepository,
			TransactionFailureRecorder failureRecorder,
			AccountService accountService,
			InFlightTransactionCounter inFlightTransactionCounter) {
		this.accountRepository = accountRepository;
		this.transactionRepository = transactionRepository;
		this.auditRepository = auditRepository;
		this.failureRecorder = failureRecorder;
		this.accountService = accountService;
		this.inFlightTransactionCounter = inFlightTransactionCounter;
	}

	@Transactional
	public AccountTransactionResponseDTO deposit(UserEntity customer, Long accountId, BigDecimal amount) {
		return deposit(customer, accountId, amount, null);
	}

	@Transactional
	public AccountTransactionResponseDTO deposit(
			UserEntity customer,
			Long accountId,
			BigDecimal amount,
			String requestedTransactionId) {
		return inFlightTransactionCounter.track(
				() -> processDeposit(customer, accountId, amount, requestedTransactionId));
	}

	private AccountTransactionResponseDTO processDeposit(
			UserEntity customer,
			Long accountId,
			BigDecimal amount,
			String requestedTransactionId) {
		Long customerId = customer == null ? null : customer.getId();
		String transactionId = null;
		String previousTransactionId = MDC.get("transactionId");
		String previousAccountNumber = MDC.get("accountNumber");
		String previousOperation = MDC.get("operation");
		String previousService = MDC.get("service");
		try {
			MDC.put("operation", "DEPOSIT");
			MDC.put("service", getClass().getSimpleName());
			transactionId = resolveTransactionId(requestedTransactionId);
			MDC.put("transactionId", logSafe(transactionId));
			Account account = lockOwnedAccount(accountId, customerId);
			MDC.put("accountNumber", AccountNumberMasker.mask(account.getAccountNumber()));
			LOGGER.info("event=operation_started");
			ensureTransactionIdIsNew(transactionId);
			ensureActive(account);
			validateAmount(amount);
			account.credit(amount);
			AccountTransaction transaction = transactionRepository.saveAndFlush(
					new AccountTransaction(AccountTransactionType.DEPOSIT, null, account, amount, transactionId));
			recordSuccess(customerId, transaction, null, account.getId());
			LOGGER.info("event=operation_completed status=SUCCESS");
			return AccountTransactionResponseDTO.from(transaction, account);
		}
		catch (RuntimeException failure) {
			RuntimeException reportedFailure = normalizeDuplicateFailure(failure);
			LOGGER.error("event=operation_completed status=FAILED errorType={}",
					reportedFailure.getClass().getSimpleName(), reportedFailure);
			recordFailure(
					customerId,
					AccountTransactionType.DEPOSIT,
					failureTransactionId(transactionId == null ? requestedTransactionId : transactionId),
					null,
					accountId,
					null,
					amount,
					reportedFailure);
			throw reportedFailure;
		}
		finally {
			restoreMdc("transactionId", previousTransactionId);
			restoreMdc("accountNumber", previousAccountNumber);
			restoreMdc("operation", previousOperation);
			restoreMdc("service", previousService);
		}
	}

	@Transactional
	public AccountTransactionResponseDTO withdraw(UserEntity customer, Long accountId, BigDecimal amount) {
		return withdraw(customer, accountId, amount, null);
	}

	@Transactional
	public AccountTransactionResponseDTO withdraw(
			UserEntity customer,
			Long accountId,
			BigDecimal amount,
			String requestedTransactionId) {
		return inFlightTransactionCounter.track(
				() -> processWithdraw(customer, accountId, amount, requestedTransactionId));
	}

	private AccountTransactionResponseDTO processWithdraw(
			UserEntity customer,
			Long accountId,
			BigDecimal amount,
			String requestedTransactionId) {
		Long customerId = customer == null ? null : customer.getId();
		String transactionId = null;
		String previousTransactionId = MDC.get("transactionId");
		String previousAccountNumber = MDC.get("accountNumber");
		String previousOperation = MDC.get("operation");
		String previousService = MDC.get("service");
		try {
			MDC.put("operation", "WITHDRAWAL");
			MDC.put("service", getClass().getSimpleName());
			transactionId = resolveTransactionId(requestedTransactionId);
			MDC.put("transactionId", logSafe(transactionId));
			Account account = lockOwnedAccount(accountId, customerId);
			MDC.put("accountNumber", AccountNumberMasker.mask(account.getAccountNumber()));
			LOGGER.info("event=operation_started");
			ensureTransactionIdIsNew(transactionId);
			ensureActive(account);
			validateAmount(amount);
			account.debit(amount);
			AccountTransaction transaction = transactionRepository.saveAndFlush(
					new AccountTransaction(AccountTransactionType.WITHDRAWAL, account, null, amount, transactionId));
			recordSuccess(customerId, transaction, account.getId(), null);
			LOGGER.info("event=operation_completed status=SUCCESS");
			return AccountTransactionResponseDTO.from(transaction, account);
		}
		catch (RuntimeException failure) {
			RuntimeException reportedFailure = normalizeDuplicateFailure(failure);
			LOGGER.error("event=operation_completed status=FAILED errorType={}",
					reportedFailure.getClass().getSimpleName(), reportedFailure);
			recordFailure(
					customerId,
					AccountTransactionType.WITHDRAWAL,
					failureTransactionId(transactionId == null ? requestedTransactionId : transactionId),
					accountId,
					null,
					null,
					amount,
					reportedFailure);
			throw reportedFailure;
		}
		finally {
			restoreMdc("transactionId", previousTransactionId);
			restoreMdc("accountNumber", previousAccountNumber);
			restoreMdc("operation", previousOperation);
			restoreMdc("service", previousService);
		}
	}

	@Transactional
	public AccountTransactionResponseDTO transfer(
			UserEntity customer,
			Long sourceAccountId,
			String destinationAccountNumber,
			BigDecimal amount) {
		return transfer(customer, sourceAccountId, destinationAccountNumber, amount, null);
	}

	@Transactional
	public AccountTransactionResponseDTO transfer(
			UserEntity customer,
			Long sourceAccountId,
			String destinationAccountNumber,
			BigDecimal amount,
			String requestedTransactionId) {
		return inFlightTransactionCounter.track(
				() -> processTransfer(
						customer, sourceAccountId, destinationAccountNumber, amount, requestedTransactionId));
	}

	private AccountTransactionResponseDTO processTransfer(
			UserEntity customer,
			Long sourceAccountId,
			String destinationAccountNumber,
			BigDecimal amount,
			String requestedTransactionId) {
		Long customerId = customer == null ? null : customer.getId();
		Long destinationId = null;
		String transactionId = null;
		String previousTransactionId = MDC.get("transactionId");
		String previousAccountNumber = MDC.get("accountNumber");
		String previousOperation = MDC.get("operation");
		String previousService = MDC.get("service");
		try {
			MDC.put("operation", "TRANSFER");
			MDC.put("service", getClass().getSimpleName());
			transactionId = resolveTransactionId(requestedTransactionId);
			MDC.put("transactionId", logSafe(transactionId));
			Long sourceId = accountRepository.findIdByIdAndCustomer_Id(sourceAccountId, customerId)
					.orElseThrow(AccountNotFoundException::new);
			destinationId = accountRepository.findIdByAccountNumber(destinationAccountNumber)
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
			MDC.put(
					"accountNumber",
					AccountNumberMasker.mask(source.getAccountNumber())
							+ "->" + AccountNumberMasker.mask(destination.getAccountNumber()));
			LOGGER.info("event=operation_started");

			ensureTransactionIdIsNew(transactionId);
			ensureActive(source);
			ensureActive(destination);
			validateAmount(amount);
			source.debit(amount);
			destination.credit(amount);
			AccountTransaction transaction = transactionRepository.saveAndFlush(
					new AccountTransaction(
							AccountTransactionType.TRANSFER,
							source,
							destination,
							amount,
							transactionId));
			recordSuccess(customerId, transaction, source.getId(), destination.getId());
			LOGGER.info("event=operation_completed status=SUCCESS");
			return AccountTransactionResponseDTO.from(transaction, source);
		}
		catch (RuntimeException failure) {
			RuntimeException reportedFailure = normalizeDuplicateFailure(failure);
			LOGGER.error("event=operation_completed status=FAILED errorType={}",
					reportedFailure.getClass().getSimpleName(), reportedFailure);
			recordFailure(
					customerId,
					AccountTransactionType.TRANSFER,
					failureTransactionId(transactionId == null ? requestedTransactionId : transactionId),
					sourceAccountId,
					destinationId,
					destinationAccountNumber,
					amount,
					reportedFailure);
			throw reportedFailure;
		}
		finally {
			restoreMdc("transactionId", previousTransactionId);
			restoreMdc("accountNumber", previousAccountNumber);
			restoreMdc("operation", previousOperation);
			restoreMdc("service", previousService);
		}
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

	private String resolveTransactionId(String requestedTransactionId) {
		if (requestedTransactionId == null) {
			return UUID.randomUUID().toString();
		}
		if (requestedTransactionId.isBlank() || requestedTransactionId.length() > 64) {
			throw new InvalidBankingOperationException("Transaction ID must contain between 1 and 64 characters.");
		}
		return requestedTransactionId;
	}

	private String failureTransactionId(String requestedTransactionId) {
		if (requestedTransactionId == null || requestedTransactionId.length() <= 64) {
			return requestedTransactionId;
		}
		return requestedTransactionId.substring(0, 64);
	}

	private static String logSafe(String value) {
		return value.replaceAll("[^A-Za-z0-9._-]", "_");
	}

	private static void restoreMdc(String key, String previousValue) {
		if (previousValue == null) {
			MDC.remove(key);
		}
		else {
			MDC.put(key, previousValue);
		}
	}

	private void ensureTransactionIdIsNew(String transactionId) {
		if (transactionRepository.existsByTransactionId(transactionId)) {
			throw new DuplicateTransactionException();
		}
	}

	private RuntimeException normalizeDuplicateFailure(RuntimeException failure) {
		if (failure instanceof DataIntegrityViolationException) {
			for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
				if (cause instanceof ConstraintViolationException constraintViolation
						&& "uk_account_transactions_transaction_id".equals(constraintViolation.getConstraintName())) {
					return new DuplicateTransactionException();
				}
			}
		}
		return failure;
	}

	private void recordSuccess(
			Long customerId,
			AccountTransaction transaction,
			Long fromAccountId,
			Long toAccountId) {
		auditRepository.saveAndFlush(new TransactionAudit(
				customerId,
				transaction,
				transaction.getType(),
				fromAccountId,
				toAccountId));
	}

	private void recordFailure(
			Long customerId,
			AccountTransactionType type,
			String transactionId,
			Long fromAccountId,
			Long toAccountId,
			String destinationAccountNumber,
			BigDecimal amount,
			RuntimeException failure) {
		try {
			failureRecorder.record(
					customerId,
					type,
					transactionId,
					fromAccountId,
					toAccountId,
					destinationAccountNumber,
					amount,
					failure);
		}
		catch (RuntimeException recordingFailure) {
			failure.addSuppressed(recordingFailure);
		}
	}
}
