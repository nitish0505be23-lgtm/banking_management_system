package com.banking.banking_transaction_system.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import com.banking.banking_transaction_system.account.entity.Account;
import com.banking.banking_transaction_system.account.repository.AccountRepository;
import com.banking.banking_transaction_system.account.service.AccountService;
import com.banking.banking_transaction_system.transaction.repository.AccountTransactionRepository;
import com.banking.banking_transaction_system.transaction.repository.FailedTransactionRepository;
import com.banking.banking_transaction_system.transaction.repository.TransactionAuditRepository;
import com.banking.banking_transaction_system.transaction.service.BankingTransactionService;
import com.banking.banking_transaction_system.user.entity.UserEntity;
import com.banking.banking_transaction_system.user.repository.UserRepository;

import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
@Tag("performance")
class TransactionPerformanceSimulationTest {

	private static final int MINIMUM_TRANSACTIONS_PER_WORKLOAD = 50_000;
	private static final List<Integer> WORKER_COUNTS = List.of(1, 5, 10, 20);
	private static final BigDecimal TRANSACTION_AMOUNT = new BigDecimal("1.00");
	private static final int ACCOUNTS_PER_WORKLOAD = 20;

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

	@Autowired
	private javax.sql.DataSource dataSource;

	@Test
	@EnabledIfSystemProperty(named = "runPerformanceSimulation", matches = "true")
	void comparesTransactionThroughputAcrossWorkerCounts() throws Exception {
		int transactionsPerWorkload = Integer.getInteger(
				"performance.transactionsPerWorkload",
				MINIMUM_TRANSACTIONS_PER_WORKLOAD);
		assertTrue(transactionsPerWorkload >= MINIMUM_TRANSACTIONS_PER_WORKLOAD,
				"Each worker-count run must process at least 50,000 transactions.");
		Integer selectedWorkerCount = Integer.getInteger("performance.workerCount");
		List<Integer> workerCounts = selectedWorkerCount == null
				? WORKER_COUNTS
				: List.of(selectedWorkerCount);
		assertTrue(workerCounts.stream().allMatch(workerCount -> workerCount > 0),
				"Worker count must be positive.");

		String runId = UUID.randomUUID().toString();
		UserEntity customer = userRepository.saveAndFlush(new UserEntity(
				"Performance Test",
				UUID.randomUUID() + "@example.com",
				"unused-performance-password"));
		List<Account> accounts = new ArrayList<>();
		List<Measurement> measurements = new ArrayList<>();
		try {
			for (int index = 0; index < ACCOUNTS_PER_WORKLOAD; index++) {
				accounts.add(accountService.createForCustomer(customer));
			}
			for (int workers : workerCounts) {
				measurements.add(runWorkload(customer, accounts, runId, workers, transactionsPerWorkload));
			}
			String report = formatReport(transactionsPerWorkload, measurements);
			Path reportPath = Path.of("target", "performance-summary.md");
			Files.createDirectories(reportPath.getParent());
			Files.writeString(reportPath, report);
			System.out.println(report);

			for (Measurement measurement : measurements) {
				assertEquals(transactionsPerWorkload, measurement.successfulTransactions(),
						"Unexpected failed transactions at " + measurement.workerCount() + " workers: "
								+ measurement.sampleFailures());
				assertEquals(transactionsPerWorkload, measurement.persistedTransactions(),
						"PostgreSQL transaction count did not match submitted work.");
				assertEquals(transactionsPerWorkload, measurement.persistedAudits(),
						"Audit row count did not match successful transactions.");
			}
		}
		finally {
			auditRepository.deleteAllByCustomerId(customer.getId());
			failedTransactionRepository.deleteAllByCustomerId(customer.getId());
			List<Account> savedAccounts = accountRepository
					.findAllByCustomer_IdOrderByCreatedAtDescIdDesc(customer.getId());
			if (!savedAccounts.isEmpty()) {
				transactionRepository.deleteAllByAccountIds(
						savedAccounts.stream().map(Account::getId).toList());
			}
			accountRepository.deleteAll(savedAccounts);
			userRepository.delete(customer);
		}
	}

	private Measurement runWorkload(
			UserEntity customer,
			List<Account> accounts,
			String runId,
			int workerCount,
			int transactionCount) throws Exception {
		List<Long> accountIds = accounts.stream().map(Account::getId).toList();
		long auditCountBefore = auditRepository.countByCustomerId(customer.getId());
		long transactionCountBefore = transactionRepository.countByToAccount_IdIn(accountIds);
		DatabaseStats databaseBefore = readDatabaseStats();
		HikariPoolMXBean pool = dataSource.unwrap(HikariDataSource.class).getHikariPoolMXBean();
		AtomicInteger peakActiveConnections = new AtomicInteger();
		AtomicInteger peakWaitingThreads = new AtomicInteger();
		ScheduledExecutorService monitor = Executors.newSingleThreadScheduledExecutor();
		monitor.scheduleAtFixedRate(() -> samplePool(pool, peakActiveConnections, peakWaitingThreads),
				0, 5, TimeUnit.MILLISECONDS);

		AtomicLong successes = new AtomicLong();
		AtomicLong failures = new AtomicLong();
		ConcurrentLinkedQueue<String> sampleFailures = new ConcurrentLinkedQueue<>();
		ExecutorService executor = Executors.newFixedThreadPool(workerCount);
		CountDownLatch ready = new CountDownLatch(workerCount);
		CountDownLatch start = new CountDownLatch(1);
		List<Future<?>> futures = new ArrayList<>();
		long startNanos = System.nanoTime();
		try {
			for (int worker = 0; worker < workerCount; worker++) {
				final int workerIndex = worker;
				futures.add(executor.submit(() -> {
					ready.countDown();
					if (!start.await(30, TimeUnit.SECONDS)) {
						throw new IllegalStateException("Timed out waiting to start the workload.");
					}
					for (int index = workerIndex; index < transactionCount; index += workerCount) {
						try {
							transactionService.deposit(
									customer,
									accountIds.get(index % accountIds.size()),
									TRANSACTION_AMOUNT,
									"perf-" + runId + "-" + workerCount + "-" + index);
							successes.incrementAndGet();
						}
						catch (RuntimeException failure) {
							failures.incrementAndGet();
							if (sampleFailures.size() < 5) {
								sampleFailures.add(failure.getClass().getSimpleName() + ": " + failure.getMessage());
							}
						}
					}
					return null;
				}));
			}
			assertTrue(ready.await(30, TimeUnit.SECONDS), "Workers did not become ready.");
			startNanos = System.nanoTime();
			start.countDown();
			for (Future<?> future : futures) {
				future.get();
			}
		}
		finally {
			executor.shutdownNow();
			monitor.shutdownNow();
		}
		double elapsedSeconds = (System.nanoTime() - startNanos) / 1_000_000_000.0;
		samplePool(pool, peakActiveConnections, peakWaitingThreads);
		DatabaseStats databaseAfter = readDatabaseStats();
		long persistedAudits = auditRepository.countByCustomerId(customer.getId()) - auditCountBefore;
		long persistedTransactions = transactionRepository.countByToAccount_IdIn(accountIds) - transactionCountBefore;
		return new Measurement(
				workerCount,
				transactionCount,
				successes.get(),
				failures.get(),
				elapsedSeconds,
				successes.get() / elapsedSeconds,
				peakActiveConnections.get(),
				peakWaitingThreads.get(),
				persistedTransactions,
				persistedAudits,
				databaseAfter.delta(databaseBefore),
				List.copyOf(sampleFailures));
	}

	private void samplePool(
			HikariPoolMXBean pool,
			AtomicInteger peakActiveConnections,
			AtomicInteger peakWaitingThreads) {
		if (pool != null) {
			peakActiveConnections.accumulateAndGet(pool.getActiveConnections(), Math::max);
			peakWaitingThreads.accumulateAndGet(pool.getThreadsAwaitingConnection(), Math::max);
		}
	}

	private DatabaseStats readDatabaseStats() {
		return jdbcTemplate.queryForObject("""
				SELECT xact_commit, xact_rollback, blks_hit, blks_read, deadlocks
				FROM pg_stat_database
				WHERE datname = current_database()
				""", (resultSet, rowNumber) -> new DatabaseStats(
				resultSet.getLong("xact_commit"),
				resultSet.getLong("xact_rollback"),
				resultSet.getLong("blks_hit"),
				resultSet.getLong("blks_read"),
				resultSet.getLong("deadlocks")));
	}

	private String formatReport(int transactionCount, List<Measurement> measurements) {
		StringBuilder report = new StringBuilder("""
				# Banking Transaction Performance Summary

				- Database: PostgreSQL
				- Transactions per workload: %d
				- Workloads run sequentially; each workload uses the same transaction service and persisted account data.

				| Workers | Submitted | Successful | Failed | Elapsed (s) | TPS | Peak DB connections | Peak pool waiters | DB commits | DB rollbacks | Blocks hit/read | Deadlocks |
				|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
				""".formatted(transactionCount));
		for (Measurement measurement : measurements) {
			DatabaseStats delta = measurement.databaseStats();
			report.append(String.format(
					Locale.ROOT,
					"| %d | %d | %d | %d | %.3f | %.2f | %d | %d | %d | %d | %d/%d | %d |%n",
					measurement.workerCount(),
					measurement.submittedTransactions(),
					measurement.successfulTransactions(),
					measurement.failedTransactions(),
					measurement.elapsedSeconds(),
					measurement.transactionsPerSecond(),
					measurement.peakActiveConnections(),
					measurement.peakWaitingThreads(),
					delta.commits(),
					delta.rollbacks(),
					delta.blocksHit(),
					delta.blocksRead(),
					delta.deadlocks()));
		}
		report.append("""

				## Database and pool observations

				- Peak pool waiters above zero indicate worker contention for the configured Hikari connection pool.
				- PostgreSQL commit, rollback, buffer-read, and deadlock deltas are sampled from `pg_stat_database` around each workload.
				- This run does not capture CPU or disk latency; correlate TPS with PostgreSQL and host monitoring before drawing capacity conclusions.

				## Persisted results

				| Workers | Account transactions persisted | Audit rows persisted | Sample failures |
				|---:|---:|---:|---|
				""");
		for (Measurement measurement : measurements) {
			report.append(String.format(
					Locale.ROOT,
					"| %d | %d | %d | %s |%n",
					measurement.workerCount(),
					measurement.persistedTransactions(),
					measurement.persistedAudits(),
					measurement.sampleFailures().isEmpty()
							? "None"
							: String.join("; ", measurement.sampleFailures())));
		}
		return report.toString();
	}

	private record DatabaseStats(long commits, long rollbacks, long blocksHit, long blocksRead, long deadlocks) {

		private DatabaseStats delta(DatabaseStats before) {
			return new DatabaseStats(
					commits - before.commits,
					rollbacks - before.rollbacks,
					blocksHit - before.blocksHit,
					blocksRead - before.blocksRead,
					deadlocks - before.deadlocks);
		}
	}

	private record Measurement(
			int workerCount,
			int submittedTransactions,
			long successfulTransactions,
			long failedTransactions,
			double elapsedSeconds,
			double transactionsPerSecond,
			int peakActiveConnections,
			int peakWaitingThreads,
			long persistedTransactions,
			long persistedAudits,
			DatabaseStats databaseStats,
			List<String> sampleFailures) {
	}
}
