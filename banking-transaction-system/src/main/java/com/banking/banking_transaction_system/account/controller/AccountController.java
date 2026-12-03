package com.banking.banking_transaction_system.account.controller;

import java.util.List;

import com.banking.banking_transaction_system.account.dto.AccountBalanceResponseDTO;
import com.banking.banking_transaction_system.account.dto.AccountCreationRequest;
import com.banking.banking_transaction_system.account.dto.AccountResponseDTO;
import com.banking.banking_transaction_system.account.entity.Account;
import com.banking.banking_transaction_system.account.service.AccountService;
import com.banking.banking_transaction_system.transaction.dto.AccountTransactionResponseDTO;
import com.banking.banking_transaction_system.transaction.dto.MoneyMovementRequest;
import com.banking.banking_transaction_system.transaction.service.BankingTransactionService;
import com.banking.banking_transaction_system.user.entity.UserEntity;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

	private final AccountService accountService;
	private final BankingTransactionService transactionService;

	public AccountController(AccountService accountService, BankingTransactionService transactionService) {
		this.accountService = accountService;
		this.transactionService = transactionService;
	}

	@GetMapping
	public List<AccountResponseDTO> accounts(@AuthenticationPrincipal UserEntity customer) {
		return accountService.getAccountsForCustomer(customer).stream()
				.map(AccountResponseDTO::from)
				.toList();
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public AccountResponseDTO createAccount(
			@AuthenticationPrincipal UserEntity customer,
			@Valid @RequestBody AccountCreationRequest request) {
		throw new org.springframework.web.server.ResponseStatusException(
				HttpStatus.GONE,
				"Direct account opening is disabled. Submit an account application for admin approval.");
	}

	@GetMapping("/{accountId}")
	public AccountResponseDTO account(
			@AuthenticationPrincipal UserEntity customer,
			@PathVariable Long accountId) {
		return AccountResponseDTO.from(accountService.getForCustomer(customer, accountId));
	}

	@GetMapping("/my-account")
	public AccountResponseDTO myAccount(@AuthenticationPrincipal UserEntity customer) {
		return AccountResponseDTO.from(accountService.getForCustomer(customer));
	}

	@GetMapping("/balance")
	public AccountBalanceResponseDTO balance(@AuthenticationPrincipal UserEntity customer) {
		Account account = accountService.getForCustomer(customer);
		return new AccountBalanceResponseDTO(account.getAccountNumber(), account.getBalance());
	}

	@GetMapping("/details")
	public AccountResponseDTO details(@AuthenticationPrincipal UserEntity customer) {
		return AccountResponseDTO.from(accountService.getForCustomer(customer));
	}

	@GetMapping("/{accountId}/transactions")
	public List<AccountTransactionResponseDTO> transactions(
			@AuthenticationPrincipal UserEntity customer,
			@PathVariable Long accountId) {
		return transactionService.history(customer, accountId);
	}

	@PostMapping("/{accountId}/deposit")
	@ResponseStatus(HttpStatus.CREATED)
	public AccountTransactionResponseDTO deposit(
			@AuthenticationPrincipal UserEntity customer,
			@PathVariable Long accountId,
			@Valid @RequestBody MoneyMovementRequest request) {
		return transactionService.deposit(customer, accountId, request.amount(), request.transactionId());
	}

	@PostMapping("/{accountId}/withdraw")
	@ResponseStatus(HttpStatus.CREATED)
	public AccountTransactionResponseDTO withdraw(
			@AuthenticationPrincipal UserEntity customer,
			@PathVariable Long accountId,
			@Valid @RequestBody MoneyMovementRequest request) {
		return transactionService.withdraw(customer, accountId, request.amount(), request.transactionId());
	}
}
