package com.banking.banking_transaction_system.transaction.controller;

import com.banking.banking_transaction_system.transaction.dto.AccountTransactionResponseDTO;
import com.banking.banking_transaction_system.transaction.dto.TransferRequest;
import com.banking.banking_transaction_system.transaction.service.BankingTransactionService;
import com.banking.banking_transaction_system.user.entity.UserEntity;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TransferController {

	private final BankingTransactionService transactionService;

	public TransferController(BankingTransactionService transactionService) {
		this.transactionService = transactionService;
	}

	@PostMapping("/api/transfers")
	@ResponseStatus(HttpStatus.CREATED)
	public AccountTransactionResponseDTO transfer(
			@AuthenticationPrincipal UserEntity customer,
			@Valid @RequestBody TransferRequest request) {
		return transactionService.transfer(
				customer,
				request.sourceAccountId(),
				request.destinationAccountNumber(),
				request.amount(),
				request.transactionId());
	}
}
