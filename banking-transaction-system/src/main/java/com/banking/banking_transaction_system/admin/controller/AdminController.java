package com.banking.banking_transaction_system.admin.controller;

import java.time.LocalDate;

import com.banking.banking_transaction_system.account.enums.AccountStatus;
import com.banking.banking_transaction_system.admin.dashboard.dto.AdminDashboardResponse;
import com.banking.banking_transaction_system.admin.dashboard.service.AdminDashboardService;
import com.banking.banking_transaction_system.admin.service.AdminManagementService;
import com.banking.banking_transaction_system.auth.dto.AuthResponse;
import com.banking.banking_transaction_system.transaction.service.InFlightTransactionCounter;
import com.banking.banking_transaction_system.user.entity.UserEntity;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

	private final AdminDashboardService dashboardService;
	private final AdminManagementService managementService;
	private final InFlightTransactionCounter inFlightTransactionCounter;

	public AdminController(
			AdminDashboardService dashboardService,
			AdminManagementService managementService,
			InFlightTransactionCounter inFlightTransactionCounter) {
		this.dashboardService = dashboardService;
		this.managementService = managementService;
		this.inFlightTransactionCounter = inFlightTransactionCounter;
	}

	@GetMapping("/dashboard")
	public AdminDashboardResponse dashboard() {
		return dashboardService.getDashboard();
	}

	@GetMapping("/users")
	public Page<AdminManagementService.UserView> users(
			@RequestParam(required = false) String search,
			@RequestParam(required = false) String status,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size) {
		return managementService.users(search, status, pageable(page, size));
	}

	@GetMapping("/users/{userId}")
	public AdminManagementService.UserDetailView user(
			@PathVariable Long userId) {
		return managementService.userDetail(userId);
	}

	@PatchMapping("/users/{userId}/status")
	public AdminManagementService.UserView updateUserStatus(
			@PathVariable Long userId,
			@Valid @RequestBody UserStatusRequest request,
			@AuthenticationPrincipal UserEntity actor) {
		return managementService.updateUserStatus(userId, request.enabled(), actor);
	}

	@GetMapping("/accounts")
	public Page<AdminManagementService.AccountView> accounts(
			@RequestParam(required = false) String search,
			@RequestParam(required = false) String status,
			@RequestParam(required = false) String type,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size) {
		return managementService.accounts(search, status, type, pageable(page, size));
	}

	@PatchMapping("/accounts/{accountId}/status")
	public AdminManagementService.AccountView updateAccountStatus(
			@PathVariable Long accountId,
			@Valid @RequestBody AccountStatusRequest request,
			@AuthenticationPrincipal UserEntity actor) {
		return managementService.updateAccountStatus(accountId, request.status(), actor);
	}

	@GetMapping("/accounts/{accountId}/transactions")
	public java.util.List<AdminManagementService.TransactionView> accountTransactions(
			@PathVariable Long accountId) {
		return managementService.accountTransactions(accountId);
	}

	@GetMapping("/transactions")
	public AdminManagementService.TransactionViews transactions(
			@RequestParam(required = false) String search,
			@RequestParam(required = false) String type,
			@RequestParam(required = false) String status,
			@RequestParam(required = false) LocalDate from,
			@RequestParam(required = false) LocalDate to,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size) {
		if (from != null && to != null && from.isAfter(to)) {
			throw new org.springframework.web.server.ResponseStatusException(
					org.springframework.http.HttpStatus.BAD_REQUEST, "Start date must not be after end date.");
		}
		return managementService.transactions(search, type, status, from, to, pageable(page, size));
	}

	@GetMapping("/transactions/in-flight")
	public long inFlightTransactions() {
		return inFlightTransactionCounter.getCount();
	}

	@GetMapping("/audit-logs")
	public Page<AdminManagementService.AuditView> auditLogs(
			@RequestParam(required = false) String search,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return managementService.auditLogs(search, pageable(page, size));
	}

	@GetMapping("/analytics")
	public AdminManagementService.AnalyticsView analytics(
			@RequestParam(defaultValue = "30") int days,
			@RequestParam(defaultValue = "5") int minimumTransactions) {
		if (minimumTransactions < 0) {
			throw new org.springframework.web.server.ResponseStatusException(
					org.springframework.http.HttpStatus.BAD_REQUEST,
					"Minimum transaction count cannot be negative.");
		}
		return managementService.analytics(days, minimumTransactions);
	}

	@GetMapping("/profile")
	public AuthResponse profile(@AuthenticationPrincipal UserEntity admin) {
		return managementService.profile(admin);
	}

	@PostMapping("/settings/password")
	public void changePassword(
			@Valid @RequestBody ChangePasswordRequest request,
			@AuthenticationPrincipal UserEntity admin) {
		managementService.changePassword(admin, request.currentPassword(), request.newPassword());
	}

	private Pageable pageable(int page, int size) {
		return PageRequest.of(
				Math.max(page, 0),
				Math.min(100, Math.max(1, size)));
	}

	public record UserStatusRequest(boolean enabled) {
	}

	public record AccountStatusRequest(AccountStatus status) {
	}

	public record ChangePasswordRequest(
			@NotBlank String currentPassword,
			@NotBlank @Size(min = 8, max = 72) String newPassword) {
	}
}
