package com.banking.banking_transaction_system.account.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.banking.banking_transaction_system.account.entity.Account;
import com.banking.banking_transaction_system.account.enums.AccountStatus;
import com.banking.banking_transaction_system.account.enums.AccountType;

public record AccountResponseDTO(
		Long id,
		String accountNumber,
		BigDecimal balance,
		AccountType accountType,
		AccountStatus status,
		LocalDateTime createdAt,
		LocalDateTime updatedAt) {

	public static AccountResponseDTO from(Account account) {
		return new AccountResponseDTO(
				account.getId(),
				account.getAccountNumber(),
				account.getBalance(),
				account.getAccountType(),
				account.getStatus(),
				account.getCreatedAt(),
				account.getUpdatedAt());
	}
}
