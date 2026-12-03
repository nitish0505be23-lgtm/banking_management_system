package com.banking.banking_transaction_system.account.application.controller;

import java.util.List;

import com.banking.banking_transaction_system.account.application.dto.AccountClosureResponse;
import com.banking.banking_transaction_system.account.application.dto.ClosureRequestBody;
import com.banking.banking_transaction_system.account.application.service.AccountClosureService;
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
public class AccountClosureController {

	private final AccountClosureService closureService;

	public AccountClosureController(AccountClosureService closureService) {
		this.closureService = closureService;
	}

	@GetMapping("/my-closure-requests")
	public List<AccountClosureResponse> myRequests(@AuthenticationPrincipal UserEntity applicant) {
		return closureService.myRequests(applicant);
	}

	@PostMapping("/{accountId}/closure-requests")
	@ResponseStatus(HttpStatus.CREATED)
	public AccountClosureResponse submit(
			@AuthenticationPrincipal UserEntity applicant,
			@PathVariable Long accountId,
			@Valid @RequestBody ClosureRequestBody request) {
		return closureService.submit(applicant, accountId, request.reason());
	}
}
