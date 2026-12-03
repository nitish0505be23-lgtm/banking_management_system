package com.banking.banking_transaction_system.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import com.banking.banking_transaction_system.account.entity.Account;
import com.banking.banking_transaction_system.account.exception.AccountNotFoundException;
import com.banking.banking_transaction_system.account.exception.InsufficientFundsException;
import com.banking.banking_transaction_system.account.repository.AccountRepository;
import com.banking.banking_transaction_system.account.service.AccountService;
import com.banking.banking_transaction_system.transaction.dto.AccountTransactionResponseDTO;
import com.banking.banking_transaction_system.transaction.entity.FailedTransaction;
import com.banking.banking_transaction_system.transaction.enums.AccountTransactionType;
import com.banking.banking_transaction_system.transaction.exception.DuplicateTransactionException;
import com.banking.banking_transaction_system.transaction.repository.AccountTransactionRepository;
import com.banking.banking_transaction_system.transaction.repository.FailedTransactionRepository;
import com.banking.banking_transaction_system.transaction.repository.TransactionAuditRepository;
import com.banking.banking_transaction_system.transaction.service.BankingTransactionService;
import com.banking.banking_transaction_system.user.entity.UserEntity;
import com.banking.banking_transaction_system.user.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
class BankingTransactionServiceIntegrationTest {

	private static final int WITHDRAWAL_CONCURRENCY_ROUNDS = 25;

	@Autowired
	private BankingTransactionService transactionService;

	@Autowired
	private AccountService accountService;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private AccountRepository accountRepository;

	@Autowired
	private AccountTransactionRepository transactionRepository;

	@Autowired
	private TransactionAuditRepository auditRepository;

	@Autowired
	private FailedTransactionRepository failedTransactionRepository;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private UserEntity customer;
	private Account account;
	private Account secondAccount;

	@BeforeEach
	void setUp() {
		customer = userRepository.saveAndFlush(new UserEntity(
				"Transaction Test",
				UUID.randomUUID() + "@example.com",
				"unused-test-password"));
		account = accountService.createForCustomer(customer);
		secondAccount = accountService.createForCustomer(customer);
	}

	// @AfterEach
	// void cleanUp() {
	// 	if (customer == null) {
	// 		return;
	// 	}
	// 	auditRepository.deleteAllByCustomerId(customer.getId());
	// 	failedTransactionRepository.deleteAllByCustomerId(customer.getId());
	// 	List<Account> accounts = accountRepository
	// 			.findAllByCustomer_IdOrderByCreatedAtDescIdDesc(customer.getId());
	// 	if (!accounts.isEmpty()) {
	// 		transactionRepository.deleteAllByAccountIds(accounts.stream().map(Account::getId).toList());
	// 	}
	// 	accountRepository.deleteAll(accounts);
	// 	userRepository.delete(customer);
	// }

	@Test
	void depositsAndWithdrawalsPersistTheirBalancesAndAuditRecords() {
		AccountTransactionResponseDTO deposit = transactionService.deposit(
				customer, account.getId(), new BigDecimal("10000.00"));
		AccountTransactionResponseDTO withdrawal = transactionService.withdraw(
				customer, account.getId(), new BigDecimal("2500.00"));

		assertEquals(new BigDecimal("7500.00"),
				accountRepository.findById(account.getId()).orElseThrow().getBalance());
		assertEquals(AccountTransactionType.DEPOSIT, deposit.type());
		assertEquals(AccountTransactionType.WITHDRAWAL, withdrawal.type());
		assertTrue(deposit.transactionId() != null && !deposit.transactionId().isBlank());
		assertEquals(2, auditRepository.countByCustomerId(customer.getId()));
		assertEquals(0, failedTransactionRepository.findAllByCustomerId(customer.getId()).size());
	}

	@Test
	void transfersBetweenAccountsUpdateBothBalancesAndStoreOneTransaction() {
		transactionService.deposit(customer, account.getId(), new BigDecimal("5000.00"));

		AccountTransactionResponseDTO transfer = transactionService.transfer(
				customer,
				account.getId(),
				secondAccount.getAccountNumber(),
				new BigDecimal("1750.00"));

		assertEquals(new BigDecimal("3250.00"),
				accountRepository.findById(account.getId()).orElseThrow().getBalance());
		assertEquals(new BigDecimal("1750.00"),
				accountRepository.findById(secondAccount.getId()).orElseThrow().getBalance());
		assertEquals(AccountTransactionType.TRANSFER, transfer.type());
		assertEquals(2, auditRepository.countByCustomerId(customer.getId()));
	}

	@Test
	void insufficientFundsAndInvalidAccountAreRecordedWithoutChangingBalances() {
		transactionService.deposit(customer, account.getId(), new BigDecimal("200.00"));

		assertThrows(InsufficientFundsException.class,
				() -> transactionService.withdraw(customer, account.getId(), new BigDecimal("201.00")));
		assertThrows(AccountNotFoundException.class,
				() -> transactionService.withdraw(customer, Long.MAX_VALUE, new BigDecimal("1.00")));

		assertEquals(new BigDecimal("200.00"),
				accountRepository.findById(account.getId()).orElseThrow().getBalance());
		List<FailedTransaction> failures = failedTransactionRepository.findAllByCustomerId(customer.getId());
		assertEquals(2, failures.size());
		assertTrue(failures.stream().anyMatch(failure ->
				failure.getExceptionType().equals(InsufficientFundsException.class.getSimpleName())));
		assertTrue(failures.stream().anyMatch(failure ->
				failure.getExceptionType().equals(AccountNotFoundException.class.getSimpleName())));
	}

	@Test
	void transferRollsBackBothBalancesWhenTransactionInsertFails() {
		transactionService.deposit(customer, account.getId(), new BigDecimal("500.00"));
		String transactionId = "rollback-test-" + UUID.randomUUID();

		try {
			jdbcTemplate.execute(
					"DROP TRIGGER IF EXISTS bankflow_test_fail_transaction_insert ON account_transactions");
			jdbcTemplate.execute("""
					CREATE OR REPLACE FUNCTION bankflow_test_fail_transaction_insert()
					RETURNS trigger
					LANGUAGE plpgsql
					AS $$
					BEGIN
						IF NEW.transaction_id LIKE 'rollback-test-%' THEN
							RAISE EXCEPTION 'Forced transaction insert failure';
						END IF;
						RETURN NEW;
					END;
					$$
					""");
			jdbcTemplate.execute("""
					CREATE TRIGGER bankflow_test_fail_transaction_insert
					BEFORE INSERT ON account_transactions
					FOR EACH ROW
					EXECUTE FUNCTION bankflow_test_fail_transaction_insert()
					""");

			assertThrows(RuntimeException.class, () -> transactionService.transfer(
					customer,
					account.getId(),
					secondAccount.getAccountNumber(),
					new BigDecimal("125.00"),
					transactionId));

			assertEquals(new BigDecimal("500.00"),
					accountRepository.findById(account.getId()).orElseThrow().getBalance());
			assertEquals(new BigDecimal("0.00"),
					accountRepository.findById(secondAccount.getId()).orElseThrow().getBalance());
			assertTrue(transactionRepository.findByTransactionId(transactionId).isEmpty());
			FailedTransaction failure = failedTransactionRepository.findAllByCustomerId(customer.getId()).stream()
					.filter(item -> transactionId.equals(item.getTransactionId()))
					.findFirst()
					.orElse(null);
			assertNotNull(failure, "The failed transfer should be recorded independently of the rollback.");
		}
		finally {
			jdbcTemplate.execute(
					"DROP TRIGGER IF EXISTS bankflow_test_fail_transaction_insert ON account_transactions");
			jdbcTemplate.execute(
					"DROP FUNCTION IF EXISTS bankflow_test_fail_transaction_insert()");
		}
	}

	@Test
	void duplicateTransactionIdCannotApplyTheBalanceUpdateTwice() {
		String transactionId = "assignment-duplicate-" + UUID.randomUUID();
		transactionService.deposit(customer, account.getId(), new BigDecimal("100.00"), transactionId);

		DuplicateTransactionException duplicate = assertThrows(
				DuplicateTransactionException.class,
				() -> transactionService.deposit(
						customer, account.getId(), new BigDecimal("100.00"), transactionId));

		assertFalse(duplicate.getMessage().isBlank());
		assertEquals(new BigDecimal("100.00"),
				accountRepository.findById(account.getId()).orElseThrow().getBalance());
		assertEquals(1, transactionRepository.findByTransactionId(transactionId).size());
		assertEquals(1, failedTransactionRepository.findAllByCustomerId(customer.getId()).size());
	}

	@Test
	void concurrentWithdrawalsCannotOverdrawTheAccount() throws Exception {
		for (int round = 0; round < WITHDRAWAL_CONCURRENCY_ROUNDS; round++) {
			Account roundAccount = round == 0 ? account : accountService.createForCustomer(customer);
			transactionService.deposit(customer, roundAccount.getId(), new BigDecimal("10000.00"));
			List<Boolean> results = executeTogether(
					() -> tryWithdraw(roundAccount.getId(), new BigDecimal("7000.00")),
					() -> tryWithdraw(roundAccount.getId(), new BigDecimal("5000.00")));

			assertEquals(1, results.stream().filter(Boolean::booleanValue).count(), "Round " + round);
			assertEquals(1, results.stream().filter(result -> !result).count(), "Round " + round);
			BigDecimal finalBalance = accountRepository.findById(roundAccount.getId()).orElseThrow().getBalance();
			assertTrue(finalBalance.equals(new BigDecimal("3000.00"))
					|| finalBalance.equals(new BigDecimal("5000.00")), "Round " + round);
			assertTrue(finalBalance.signum() >= 0, "Round " + round);
		}
		assertEquals(WITHDRAWAL_CONCURRENCY_ROUNDS,
				failedTransactionRepository.findAllByCustomerId(customer.getId()).size());
	}

	@Test
	void simultaneousRequestsWithTheSameTransactionIdOnlyUpdateTheBalanceOnce() throws Exception {
		String transactionId = "assignment-concurrent-" + UUID.randomUUID();
		List<Boolean> results = executeTogether(
				() -> tryDeposit(new BigDecimal("125.00"), transactionId),
				() -> tryDeposit(new BigDecimal("125.00"), transactionId));

		assertEquals(1, results.stream().filter(Boolean::booleanValue).count());
		assertEquals(1, results.stream().filter(result -> !result).count());
		assertEquals(new BigDecimal("125.00"),
				accountRepository.findById(account.getId()).orElseThrow().getBalance());
		assertEquals(1, transactionRepository.findByTransactionId(transactionId).size());
		assertEquals(
				DuplicateTransactionException.class.getSimpleName(),
				failedTransactionRepository.findAllByCustomerId(customer.getId()).get(0).getExceptionType());
	}

	private boolean tryWithdraw(Long accountId, BigDecimal amount) {
		try {
			transactionService.withdraw(customer, accountId, amount, UUID.randomUUID().toString());
			return true;
		}
		catch (InsufficientFundsException expected) {
			return false;
		}
	}

	private boolean tryDeposit(BigDecimal amount, String transactionId) {
		try {
			transactionService.deposit(customer, account.getId(), amount, transactionId);
			return true;
		}
		catch (DuplicateTransactionException expected) {
			return false;
		}
	}

	@SafeVarargs
	private final List<Boolean> executeTogether(Callable<Boolean>... operations) throws Exception {
		ExecutorService executor = Executors.newFixedThreadPool(operations.length);
		CountDownLatch ready = new CountDownLatch(operations.length);
		CountDownLatch start = new CountDownLatch(1);
		List<Future<Boolean>> futures = new ArrayList<>();
		try {
			for (Callable<Boolean> operation : operations) {
				futures.add(executor.submit(() -> {
					ready.countDown();
					if (!start.await(10, java.util.concurrent.TimeUnit.SECONDS)) {
						throw new IllegalStateException("Timed out waiting to start concurrent transaction.");
					}
					return operation.call();
				}));
			}
			assertTrue(ready.await(10, java.util.concurrent.TimeUnit.SECONDS));
			start.countDown();
			List<Boolean> results = new ArrayList<>();
			for (Future<Boolean> future : futures) {
				results.add(future.get());
			}
			return results;
		}
		finally {
			executor.shutdownNow();
		}
	}
}
