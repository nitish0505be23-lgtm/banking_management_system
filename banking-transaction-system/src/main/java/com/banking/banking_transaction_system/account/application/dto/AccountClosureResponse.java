package com.banking.banking_transaction_system.account.application.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.banking.banking_transaction_system.account.application.enums.AccountClosureStatus;

public record AccountClosureResponse(
		Long id,
		Long accountId,
		String accountNumber,
		String accountHolder,
		BigDecimal balance,
		String reason,
		AccountClosureStatus status,
		Instant requestedAt,
		Instant reviewedAt,
		String reviewedBy,
		String rejectionReason) {
}
