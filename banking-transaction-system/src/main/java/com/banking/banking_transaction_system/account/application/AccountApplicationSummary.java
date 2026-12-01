package com.banking.banking_transaction_system.account.application;

import java.time.Instant;

import com.banking.banking_transaction_system.account.AccountType;

public record AccountApplicationSummary(
		Long id,
		Long applicantId,
		String fullName,
		String email,
		AccountType accountType,
		AccountApplicationStatus status,
		Instant submittedAt,
		Instant reviewedAt,
		String reviewedBy) {
}
