package com.banking.banking_transaction_system.account.application.controller;

import com.banking.banking_transaction_system.account.application.dto.AccountClosureResponse;
import com.banking.banking_transaction_system.account.application.dto.RejectRequest;
import com.banking.banking_transaction_system.account.application.service.AccountClosureService;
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
@RequestMapping("/api/admin/closure-requests")
public class AdminAccountClosureController {

	private final AccountClosureService closureService;

	public AdminAccountClosureController(AccountClosureService closureService) {
		this.closureService = closureService;
	}

	@GetMapping
	public Page<AccountClosureResponse> requests(
			@RequestParam(required = false) String search,
			@RequestParam(required = false) String status,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size) {
		return closureService.adminRequests(search, status, pageRequest(page, size));
	}

	@GetMapping("/pending")
	public Page<AccountClosureResponse> pending(
			@RequestParam(required = false) String search,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size) {
		return closureService.adminRequests(search, "PENDING", pageRequest(page, size));
	}

	@GetMapping("/{requestId}")
	public AccountClosureResponse details(
			@PathVariable Long requestId,
			@AuthenticationPrincipal UserEntity admin) {
		return closureService.adminRequest(requestId, admin);
	}

	@PatchMapping("/{requestId}/approve")
	public AccountClosureResponse approve(
			@PathVariable Long requestId,
			@AuthenticationPrincipal UserEntity admin) {
		return closureService.approve(requestId, admin);
	}

	@PatchMapping("/{requestId}/reject")
	public AccountClosureResponse reject(
			@PathVariable Long requestId,
			@Valid @RequestBody RejectRequest request,
			@AuthenticationPrincipal UserEntity admin) {
		return closureService.reject(requestId, request.reason(), admin);
	}

	private static PageRequest pageRequest(int page, int size) {
		return PageRequest.of(Math.max(page, 0), Math.min(100, Math.max(1, size)));
	}
}
