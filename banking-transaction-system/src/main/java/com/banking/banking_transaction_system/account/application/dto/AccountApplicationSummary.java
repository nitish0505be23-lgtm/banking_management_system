package com.banking.banking_transaction_system.account.application.dto;

import java.time.Instant;

import com.banking.banking_transaction_system.account.application.enums.AccountApplicationStatus;
import com.banking.banking_transaction_system.account.enums.AccountType;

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
