package com.banking.banking_transaction_system.account.application.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import com.banking.banking_transaction_system.account.application.enums.AccountApplicationStatus;
import com.banking.banking_transaction_system.account.enums.AccountType;

public record AdminAccountApplicationDetail(
		Long id,
		Long applicantId,
		String fullName,
		String email,
		LocalDate dateOfBirth,
		String phoneNumber,
		String residentialAddress,
		String panNumber,
		String aadhaarNumber,
		AccountType accountType,
		String occupation,
		BigDecimal annualIncome,
		AccountApplicationStatus status,
		Instant submittedAt,
		Instant reviewedAt,
		String reviewedBy,
		String rejectionReason,
		String accountNumber,
		List<AccountApplicationResponse.HistoryEntry> history) {
}
