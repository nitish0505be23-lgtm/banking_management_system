package com.banking.banking_transaction_system.admin.dashboard.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record AdminDashboardResponse(
		long totalUsers,
		long totalAccounts,
		long totalTransactions,
		BigDecimal transactionVolume,
		Long activeUsers,
		Long pendingTransactions,
		long successfulTransactions,
		long failedTransactions,
		List<DailyMetric> transactionOverview,
		List<RecentTransaction> recentTransactions,
		List<RecentUser> recentUsers) {

	public record DailyMetric(LocalDate date, long transactionCount, BigDecimal volume) {
	}

	public record RecentTransaction(
			String transactionId,
			String type,
			String fromAccountNumber,
			String toAccountNumber,
			String sender,
			String receiver,
			BigDecimal amount,
			LocalDateTime createdAt,
			String status) {
	}

	public record RecentUser(Long id, String fullName, String email, Instant registeredAt) {
	}
}
