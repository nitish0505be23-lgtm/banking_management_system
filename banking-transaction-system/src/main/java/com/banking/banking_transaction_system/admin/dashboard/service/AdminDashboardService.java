package com.banking.banking_transaction_system.admin.dashboard.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.banking.banking_transaction_system.account.entity.Account;
import com.banking.banking_transaction_system.account.repository.AccountRepository;
import com.banking.banking_transaction_system.admin.dashboard.dto.AdminDashboardResponse;
import com.banking.banking_transaction_system.transaction.entity.AccountTransaction;
import com.banking.banking_transaction_system.transaction.repository.AccountTransactionRepository;
import com.banking.banking_transaction_system.transaction.repository.FailedTransactionRepository;
import com.banking.banking_transaction_system.transaction.service.InFlightTransactionCounter;
import com.banking.banking_transaction_system.user.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminDashboardService {

	private final UserRepository userRepository;
	private final AccountRepository accountRepository;
	private final AccountTransactionRepository transactionRepository;
	private final FailedTransactionRepository failedTransactionRepository;
	private final InFlightTransactionCounter inFlightTransactionCounter;

	public AdminDashboardService(
			UserRepository userRepository,
			AccountRepository accountRepository,
			AccountTransactionRepository transactionRepository,
			FailedTransactionRepository failedTransactionRepository,
			InFlightTransactionCounter inFlightTransactionCounter) {
		this.userRepository = userRepository;
		this.accountRepository = accountRepository;
		this.transactionRepository = transactionRepository;
		this.failedTransactionRepository = failedTransactionRepository;
		this.inFlightTransactionCounter = inFlightTransactionCounter;
	}

	@Transactional(readOnly = true)
	public AdminDashboardResponse getDashboard() {
		var successfulTransactions = transactionRepository.count();
		var failedTransactions = failedTransactionRepository.count();
		var dailyMetrics = transactionRepository.dailyActivitySince(
				LocalDate.now().minusDays(6).atStartOfDay()).stream()
				.collect(Collectors.toMap(
						AccountTransactionRepository.DailyTransactionProjection::getDay,
						Function.identity()));

		var overview = new ArrayList<AdminDashboardResponse.DailyMetric>();
		for (int offset = 6; offset >= 0; offset--) {
			LocalDate date = LocalDate.now().minusDays(offset);
			var metric = dailyMetrics.get(date);
			overview.add(new AdminDashboardResponse.DailyMetric(
					date,
					metric == null ? 0 : metric.getTransactionCount(),
					metric == null ? BigDecimal.ZERO : metric.getVolume()));
		}

		var recentTransactions = transactionRepository.findTop8ByOrderByCreatedAtDesc().stream()
				.map(this::toRecentTransaction)
				.toList();
		var recentUsers = userRepository.findAllByOrderByCreatedAtDesc(
						org.springframework.data.domain.PageRequest.of(0, 5))
				.getContent().stream()
				.map(user -> new AdminDashboardResponse.RecentUser(
						user.getId(), user.getFullName(), user.getEmail(), user.getCreatedAt()))
				.toList();

		return new AdminDashboardResponse(
				userRepository.count(),
				accountRepository.count(),
				successfulTransactions + failedTransactions,
				transactionRepository.sumAllAmounts(),
				userRepository.countByEnabledTrue(),
				inFlightTransactionCounter.getCount(),
				successfulTransactions,
				failedTransactions,
				overview,
				recentTransactions,
				recentUsers);
	}

	private AdminDashboardResponse.RecentTransaction toRecentTransaction(AccountTransaction transaction) {
		Account from = transaction.getFromAccount();
		Account to = transaction.getToAccount();
		return new AdminDashboardResponse.RecentTransaction(
				transaction.getTransactionId(),
				transaction.getType().name(),
				from == null ? null : from.getAccountNumber(),
				to == null ? null : to.getAccountNumber(),
				from == null ? null : from.getCustomer().getFullName(),
				to == null ? null : to.getCustomer().getFullName(),
				transaction.getAmount(),
				transaction.getCreatedAt(),
				"SUCCESS");
	}
}
