package com.banking.banking_transaction_system.account.application.controller;

import java.time.LocalDate;

import com.banking.banking_transaction_system.account.application.dto.AccountApplicationSummary;
import com.banking.banking_transaction_system.account.application.dto.AdminAccountApplicationDetail;
import com.banking.banking_transaction_system.account.application.dto.RejectRequest;
import com.banking.banking_transaction_system.account.application.service.AccountApplicationService;
import com.banking.banking_transaction_system.user.entity.UserEntity;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/account-applications")
public class AdminAccountApplicationController {

	private final AccountApplicationService applicationService;

	public AdminAccountApplicationController(AccountApplicationService applicationService) {
		this.applicationService = applicationService;
	}

	@GetMapping
	public Page<AccountApplicationSummary> applications(
			@RequestParam(required = false) String search,
			@RequestParam(required = false) String status,
			@RequestParam(required = false) LocalDate from,
			@RequestParam(required = false) LocalDate to,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size) {
		return applicationService.adminApplications(search, status, from, to, pageRequest(page, size));
	}

	@GetMapping("/pending")
	public Page<AccountApplicationSummary> pending(
			@RequestParam(required = false) String search,
			@RequestParam(required = false) LocalDate from,
			@RequestParam(required = false) LocalDate to,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size) {
		return applicationService.adminApplications(search, "PENDING", from, to, pageRequest(page, size));
	}

	@GetMapping("/{applicationId}")
	public AdminAccountApplicationDetail details(
			@PathVariable Long applicationId,
			@AuthenticationPrincipal UserEntity admin) {
		return applicationService.adminApplication(applicationId, admin);
	}

	@PatchMapping("/{applicationId}/review")
	public AdminAccountApplicationDetail markUnderReview(
			@PathVariable Long applicationId,
			@AuthenticationPrincipal UserEntity admin) {
		return applicationService.markUnderReview(applicationId, admin);
	}

	@PatchMapping("/{applicationId}/approve")
	public AdminAccountApplicationDetail approve(
			@PathVariable Long applicationId,
			@AuthenticationPrincipal UserEntity admin) {
		return applicationService.approve(applicationId, admin);
	}

	@PatchMapping("/{applicationId}/reject")
	public AdminAccountApplicationDetail reject(
			@PathVariable Long applicationId,
			@Valid @RequestBody RejectRequest request,
			@AuthenticationPrincipal UserEntity admin) {
		return applicationService.reject(applicationId, request.reason(), admin);
	}

	private static PageRequest pageRequest(int page, int size) {
		return PageRequest.of(Math.max(page, 0), Math.min(100, Math.max(1, size)));
	}
}
