package com.banking.banking_transaction_system.account.application.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import com.banking.banking_transaction_system.account.application.enums.AccountApplicationStatus;
import com.banking.banking_transaction_system.account.enums.AccountType;

public record AccountApplicationResponse(
		Long id,
		String fullName,
		String email,
		LocalDate dateOfBirth,
		String phoneNumber,
		String residentialAddress,
		String panNumberMasked,
		String aadhaarNumberMasked,
		AccountType accountType,
		String occupation,
		BigDecimal annualIncome,
		AccountApplicationStatus status,
		Instant submittedAt,
		Instant reviewedAt,
		String reviewedBy,
		String rejectionReason,
		String accountNumber,
		List<HistoryEntry> history) {

	public record HistoryEntry(
			AccountApplicationStatus status, String actorEmail, String note, Instant changedAt) {
	}
}
