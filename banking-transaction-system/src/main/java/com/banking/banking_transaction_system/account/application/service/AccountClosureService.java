package com.banking.banking_transaction_system.account.application.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

import com.banking.banking_transaction_system.account.application.dto.AccountClosureResponse;
import com.banking.banking_transaction_system.account.application.entity.AccountClosureHistory;
import com.banking.banking_transaction_system.account.application.entity.AccountClosureRequest;
import com.banking.banking_transaction_system.account.application.enums.AccountClosureStatus;
import com.banking.banking_transaction_system.account.application.repository.AccountClosureHistoryRepository;
import com.banking.banking_transaction_system.account.application.repository.AccountClosureRequestRepository;
import com.banking.banking_transaction_system.account.entity.Account;
import com.banking.banking_transaction_system.account.enums.AccountStatus;
import com.banking.banking_transaction_system.account.repository.AccountRepository;
import com.banking.banking_transaction_system.admin.audit.entity.AdminAuditLog;
import com.banking.banking_transaction_system.admin.audit.repository.AdminAuditLogRepository;
import com.banking.banking_transaction_system.user.entity.UserEntity;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccountClosureService {

	private final AccountRepository accountRepository;
	private final AccountClosureRequestRepository closureRepository;
	private final AccountClosureHistoryRepository historyRepository;
	private final AdminAuditLogRepository auditRepository;

	public AccountClosureService(
			AccountRepository accountRepository,
			AccountClosureRequestRepository closureRepository,
			AccountClosureHistoryRepository historyRepository,
			AdminAuditLogRepository auditRepository) {
		this.accountRepository = accountRepository;
		this.closureRepository = closureRepository;
		this.historyRepository = historyRepository;
		this.auditRepository = auditRepository;
	}

	@Transactional
	public AccountClosureResponse submit(UserEntity principal, Long accountId, String reason) {
		Account account = accountRepository.findByIdAndCustomer_IdForUpdate(accountId, principal.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found."));
		if (account.getStatus() != AccountStatus.ACTIVE) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Only active accounts can be closed.");
		}
		if (account.getBalance().compareTo(BigDecimal.ZERO) != 0) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT, "Transfer or withdraw the remaining balance before requesting closure.");
		}
		AccountClosureRequest request = new AccountClosureRequest(account, reason.trim());
		account.setStatus(AccountStatus.INACTIVE);
		try {
			closureRepository.saveAndFlush(request);
		} catch (DataIntegrityViolationException exception) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT, "A closure request for this account is already pending.");
		}
		accountRepository.save(account);
		historyRepository.save(new AccountClosureHistory(
				request, AccountClosureStatus.PENDING, principal.getEmail(),
				"Closure requested; account operations are paused during review."));
		return toResponse(request);
	}

	@Transactional(readOnly = true)
	public List<AccountClosureResponse> myRequests(UserEntity principal) {
		return closureRepository.findAllByAccount_Customer_IdOrderByRequestedAtDesc(principal.getId()).stream()
				.map(this::toResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public Page<AccountClosureResponse> adminRequests(String search, String status, Pageable pageable) {
		AccountClosureStatus closureStatus = parseStatus(status);
		return closureRepository.search(search == null ? "" : search.trim(), closureStatus, pageable)
				.map(this::toResponse);
	}

	@Transactional
	public AccountClosureResponse adminRequest(Long id, UserEntity admin) {
		AccountClosureRequest request = closureRepository.findByIdForUpdate(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Closure request not found."));
		auditRepository.save(new AdminAuditLog(
				admin.getEmail(),
				"CLOSURE_REQUEST_VIEWED",
				"ACCOUNT_CLOSURE",
				id.toString(),
				"Administrator viewed account closure request " + id + "."));
		return toResponse(request);
	}

	@Transactional
	public AccountClosureResponse approve(Long id, UserEntity admin) {
		AccountClosureRequest request = lockPending(id);
		Account account = accountRepository.findByIdForUpdate(request.getAccount().getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found."));
		if (account.getBalance().compareTo(BigDecimal.ZERO) != 0) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT, "Account has a remaining balance and cannot be closed.");
		}
		if (account.getStatus() != AccountStatus.INACTIVE && account.getStatus() != AccountStatus.BLOCKED) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Account is not eligible for closure.");
		}
		account.setStatus(AccountStatus.CLOSED);
		request.approve(admin.getEmail());
		historyRepository.save(new AccountClosureHistory(
				request, AccountClosureStatus.APPROVED, admin.getEmail(), "Account closure approved."));
		auditRepository.save(new AdminAuditLog(
				admin.getEmail(), "ACCOUNT_CLOSED", "ACCOUNT", account.getId().toString(),
				"Closed account " + account.getAccountNumber() + " after approving request " + id + "."));
		return toResponse(request);
	}

	@Transactional
	public AccountClosureResponse reject(Long id, String reason, UserEntity admin) {
		AccountClosureRequest request = lockPending(id);
		Account account = accountRepository.findByIdForUpdate(request.getAccount().getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found."));
		request.reject(admin.getEmail(), reason.trim());
		if (account.getStatus() == AccountStatus.INACTIVE) {
			account.setStatus(AccountStatus.ACTIVE);
		}
		historyRepository.save(new AccountClosureHistory(
				request, AccountClosureStatus.REJECTED, admin.getEmail(), reason.trim()));
		auditRepository.save(new AdminAuditLog(
				admin.getEmail(), "CLOSURE_REQUEST_REJECTED", "ACCOUNT_CLOSURE", id.toString(),
				"Rejected closure request " + id + "."));
		return toResponse(request);
	}

	private AccountClosureRequest lockPending(Long id) {
		AccountClosureRequest request = closureRepository.findByIdForUpdate(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Closure request not found."));
		if (request.getStatus() != AccountClosureStatus.PENDING) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "This closure request has already been processed.");
		}
		return request;
	}

	private AccountClosureResponse toResponse(AccountClosureRequest request) {
		Account account = request.getAccount();
		return new AccountClosureResponse(
				request.getId(),
				account.getId(),
				account.getAccountNumber(),
				account.getCustomer().getFullName(),
				account.getBalance(),
				request.getReason(),
				request.getStatus(),
				request.getRequestedAt(),
				request.getReviewedAt(),
				request.getReviewedBy(),
				request.getRejectionReason());
	}

	private static AccountClosureStatus parseStatus(String status) {
		if (status == null || status.isBlank()) return null;
		try {
			return AccountClosureStatus.valueOf(status.toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException exception) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported closure request status.");
		}
	}
}
