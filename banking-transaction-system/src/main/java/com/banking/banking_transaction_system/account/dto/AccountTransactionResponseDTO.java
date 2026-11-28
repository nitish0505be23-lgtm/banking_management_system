package com.banking.banking_transaction_system.account.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.banking.banking_transaction_system.account.Account;
import com.banking.banking_transaction_system.account.AccountTransaction;
import com.banking.banking_transaction_system.account.AccountTransactionType;

public record AccountTransactionResponseDTO(
		Long id,
		String transactionId,
		AccountTransactionType type,
		String direction,
		BigDecimal amount,
		String counterpartyAccountNumber,
		LocalDateTime createdAt) {

	public static AccountTransactionResponseDTO from(AccountTransaction transaction, Account account) {
		boolean debit = transaction.getFromAccount() != null
				&& transaction.getFromAccount().getId().equals(account.getId());
		Account counterparty = debit ? transaction.getToAccount() : transaction.getFromAccount();
		return new AccountTransactionResponseDTO(
				transaction.getId(),
				transaction.getTransactionId(),
				transaction.getType(),
				debit ? "DEBIT" : "CREDIT",
				transaction.getAmount(),
				counterparty == null ? null : counterparty.getAccountNumber(),
				transaction.getCreatedAt());
	}
}
