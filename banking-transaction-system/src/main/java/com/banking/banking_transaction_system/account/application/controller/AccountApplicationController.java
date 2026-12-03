package com.banking.banking_transaction_system.account.application.controller;

import java.util.List;

import com.banking.banking_transaction_system.account.application.dto.AccountApplicationRequest;
import com.banking.banking_transaction_system.account.application.dto.AccountApplicationResponse;
import com.banking.banking_transaction_system.account.application.service.AccountApplicationService;
import com.banking.banking_transaction_system.user.entity.UserEntity;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/account-applications")
public class AccountApplicationController {

	private final AccountApplicationService applicationService;

	public AccountApplicationController(AccountApplicationService applicationService) {
		this.applicationService = applicationService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public AccountApplicationResponse submit(
			@AuthenticationPrincipal UserEntity applicant,
			@Valid @RequestBody AccountApplicationRequest request) {
		return applicationService.submit(applicant, request);
	}

	@GetMapping("/my")
	public List<AccountApplicationResponse> mine(@AuthenticationPrincipal UserEntity applicant) {
		return applicationService.myApplications(applicant);
	}

	@GetMapping("/{applicationId}")
	public AccountApplicationResponse mine(
			@AuthenticationPrincipal UserEntity applicant,
			@PathVariable Long applicationId) {
		return applicationService.myApplication(applicant, applicationId);
	}

	@PatchMapping("/{applicationId}/cancel")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void cancel(
			@AuthenticationPrincipal UserEntity applicant,
			@PathVariable Long applicationId) {
		applicationService.cancel(applicant, applicationId);
	}
}
