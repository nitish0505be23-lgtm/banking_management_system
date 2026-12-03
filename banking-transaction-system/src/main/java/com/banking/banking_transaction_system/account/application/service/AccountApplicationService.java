package com.banking.banking_transaction_system.account.application.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;

import com.banking.banking_transaction_system.account.application.dto.AccountApplicationRequest;
import com.banking.banking_transaction_system.account.application.dto.AccountApplicationResponse;
import com.banking.banking_transaction_system.account.application.dto.AccountApplicationSummary;
import com.banking.banking_transaction_system.account.application.dto.AdminAccountApplicationDetail;
import com.banking.banking_transaction_system.account.application.entity.AccountApplication;
import com.banking.banking_transaction_system.account.application.entity.AccountApplicationHistory;
import com.banking.banking_transaction_system.account.application.enums.AccountApplicationStatus;
import com.banking.banking_transaction_system.account.application.repository.AccountApplicationHistoryRepository;
import com.banking.banking_transaction_system.account.application.repository.AccountApplicationRepository;
import com.banking.banking_transaction_system.account.entity.Account;
import com.banking.banking_transaction_system.account.repository.AccountRepository;
import com.banking.banking_transaction_system.account.service.AccountService;
import com.banking.banking_transaction_system.admin.audit.entity.AdminAuditLog;
import com.banking.banking_transaction_system.admin.audit.repository.AdminAuditLogRepository;
import com.banking.banking_transaction_system.user.entity.UserEntity;
import com.banking.banking_transaction_system.user.repository.UserRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccountApplicationService {

	private final AccountApplicationRepository applicationRepository;
	private final AccountApplicationHistoryRepository historyRepository;
	private final AccountRepository accountRepository;
	private final AccountService accountService;
	private final UserRepository userRepository;
	private final AdminAuditLogRepository auditRepository;
	private final KycEncryptionService encryptionService;

	public AccountApplicationService(
			AccountApplicationRepository applicationRepository,
			AccountApplicationHistoryRepository historyRepository,
			AccountRepository accountRepository,
			AccountService accountService,
			UserRepository userRepository,
			AdminAuditLogRepository auditRepository,
			KycEncryptionService encryptionService) {
		this.applicationRepository = applicationRepository;
		this.historyRepository = historyRepository;
		this.accountRepository = accountRepository;
		this.accountService = accountService;
		this.userRepository = userRepository;
		this.auditRepository = auditRepository;
		this.encryptionService = encryptionService;
	}

	@Transactional
	public AccountApplicationResponse submit(UserEntity principal, AccountApplicationRequest request) {
		UserEntity applicant = userRepository.findByIdForUpdate(principal.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Applicant not found."));
		if (!applicant.isEnabled()) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This user account is suspended.");
		}
		if (applicationRepository.existsByActiveApplicantId(applicant.getId())) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT, "An account application is already pending review.");
		}

		AccountApplication application = new AccountApplication(
				applicant,
				applicant.getFullName(),
				applicant.getEmail(),
				request.dateOfBirth(),
				request.phoneNumber().trim(),
				request.residentialAddress().trim(),
				encryptionService.encrypt(request.panNumber().trim().toUpperCase(Locale.ROOT)),
				encryptionService.encrypt(request.aadhaarNumber().trim()),
				request.accountType(),
				request.occupation().trim(),
				request.annualIncome());
		try {
			applicationRepository.saveAndFlush(application);
		} catch (DataIntegrityViolationException exception) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT, "An account application is already pending review.");
		}
		historyRepository.save(new AccountApplicationHistory(
				application, AccountApplicationStatus.PENDING, applicant.getEmail(), "Application submitted."));
		return toUserResponse(application);
	}

	@Transactional(readOnly = true)
	public List<AccountApplicationResponse> myApplications(UserEntity principal) {
		return applicationRepository.findAllByApplicant_IdOrderBySubmittedAtDesc(principal.getId()).stream()
				.map(this::toUserResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public AccountApplicationResponse myApplication(UserEntity principal, Long applicationId) {
		AccountApplication application = applicationRepository
				.findByIdAndApplicant_Id(applicationId, principal.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found."));
		return toUserResponse(application);
	}

	@Transactional
	public void cancel(UserEntity principal, Long applicationId) {
		AccountApplication application = applicationRepository.findByIdForUpdate(applicationId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found."));
		if (!application.getApplicant().getId().equals(principal.getId())) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found.");
		}
		try {
			application.cancel();
		} catch (IllegalStateException exception) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "This application can no longer be cancelled.");
		}
		historyRepository.save(new AccountApplicationHistory(
				application, AccountApplicationStatus.CANCELLED, principal.getEmail(), "Cancelled by applicant."));
	}

	@Transactional(readOnly = true)
	public Page<AccountApplicationSummary> adminApplications(
			String search, String status, LocalDate from, LocalDate to, Pageable pageable) {
		AccountApplicationStatus applicationStatus = parseStatus(status);
		Instant fromTime = from == null
				? Instant.parse("0001-01-01T00:00:00Z")
				: from.atStartOfDay().toInstant(ZoneOffset.UTC);
		Instant toTime = to == null
				? Instant.parse("9999-12-31T23:59:59.999999Z")
				: to.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
		if (from != null && to != null && from.isAfter(to)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Start date must not be after end date.");
		}
		return applicationRepository.search(
						blankToEmpty(search), applicationStatus, fromTime, toTime, pageable)
				.map(this::toSummary);
	}

	@Transactional
	public AdminAccountApplicationDetail adminApplication(Long applicationId, UserEntity admin) {
		AccountApplication application = applicationRepository.findByIdForUpdate(applicationId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found."));
		auditRepository.save(new AdminAuditLog(
				admin.getEmail(),
				"APPLICATION_KYC_VIEWED",
				"ACCOUNT_APPLICATION",
				applicationId.toString(),
				"Administrator viewed KYC details for account application " + applicationId + "."));
		List<AccountApplicationResponse.HistoryEntry> history =
				historyRepository.findAllByApplication_IdOrderByChangedAtAsc(applicationId).stream()
						.map(this::toHistoryEntry)
						.toList();
		Account account = accountRepository.findByApplication_Id(applicationId).orElse(null);
		return new AdminAccountApplicationDetail(
				application.getId(),
				application.getApplicant().getId(),
				application.getFullName(),
				application.getEmail(),
				application.getDateOfBirth(),
				application.getPhoneNumber(),
				application.getResidentialAddress(),
				encryptionService.decrypt(application.getPanCiphertext()),
				encryptionService.decrypt(application.getAadhaarCiphertext()),
				application.getAccountType(),
				application.getOccupation(),
				application.getAnnualIncome(),
				application.getStatus(),
				application.getSubmittedAt(),
				application.getReviewedAt(),
				application.getReviewedBy(),
				application.getRejectionReason(),
				account == null ? null : account.getAccountNumber(),
				history);
	}

	@Transactional
	public AdminAccountApplicationDetail markUnderReview(Long applicationId, UserEntity admin) {
		AccountApplication application = lockReviewableApplication(applicationId);
		try {
			application.markUnderReview(admin.getEmail());
		} catch (IllegalStateException exception) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage());
		}
		recordHistory(application, admin.getEmail(), "Moved into review.");
		recordAdminAction(admin, "APPLICATION_UNDER_REVIEW", application, "Application moved into review.");
		return adminApplication(applicationId, admin);
	}

	@Transactional
	public AdminAccountApplicationDetail approve(Long applicationId, UserEntity admin) {
		AccountApplication application = lockReviewableApplication(applicationId);
		Account account = accountService.createForCustomer(application.getApplicant(), application.getAccountType());
		account.setApplication(application);
		accountRepository.saveAndFlush(account);
		try {
			application.approve(admin.getEmail());
		} catch (IllegalStateException exception) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage());
		}
		recordHistory(application, admin.getEmail(), "Application approved; an active account was opened with zero balance.");
		recordAdminAction(admin, "APPLICATION_APPROVED", application,
				"Approved account application " + applicationId + " and opened account " + account.getAccountNumber() + ".");
		return adminApplication(applicationId, admin);
	}

	@Transactional
	public AdminAccountApplicationDetail reject(Long applicationId, String reason, UserEntity admin) {
		AccountApplication application = lockReviewableApplication(applicationId);
		String rejectionReason = reason.trim();
		try {
			application.reject(admin.getEmail(), rejectionReason);
		} catch (IllegalStateException exception) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage());
		}
		recordHistory(application, admin.getEmail(), rejectionReason);
		recordAdminAction(admin, "APPLICATION_REJECTED", application,
				"Rejected account application " + applicationId + ".");
		return adminApplication(applicationId, admin);
	}

	private AccountApplication lockReviewableApplication(Long applicationId) {
		AccountApplication application = applicationRepository.findByIdForUpdate(applicationId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found."));
		if (application.getStatus() != AccountApplicationStatus.PENDING
				&& application.getStatus() != AccountApplicationStatus.UNDER_REVIEW) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "This application has already been processed.");
		}
		return application;
	}

	private void recordHistory(AccountApplication application, String actorEmail, String note) {
		historyRepository.save(new AccountApplicationHistory(application, application.getStatus(), actorEmail, note));
	}

	private void recordAdminAction(
			UserEntity admin, String action, AccountApplication application, String description) {
		auditRepository.save(new AdminAuditLog(
				admin.getEmail(), action, "ACCOUNT_APPLICATION", application.getId().toString(), description));
	}

	private AccountApplicationResponse toUserResponse(AccountApplication application) {
		List<AccountApplicationResponse.HistoryEntry> history =
				historyRepository.findAllByApplication_IdOrderByChangedAtAsc(application.getId()).stream()
						.map(this::toHistoryEntry)
						.toList();
		Account account = accountRepository.findByApplication_Id(application.getId()).orElse(null);
		return new AccountApplicationResponse(
				application.getId(),
				application.getFullName(),
				application.getEmail(),
				application.getDateOfBirth(),
				application.getPhoneNumber(),
				application.getResidentialAddress(),
				maskPan(encryptionService.decrypt(application.getPanCiphertext())),
				maskAadhaar(encryptionService.decrypt(application.getAadhaarCiphertext())),
				application.getAccountType(),
				application.getOccupation(),
				application.getAnnualIncome(),
				application.getStatus(),
				application.getSubmittedAt(),
				application.getReviewedAt(),
				application.getReviewedBy(),
				application.getRejectionReason(),
				account == null ? null : account.getAccountNumber(),
				history);
	}

	private AccountApplicationSummary toSummary(AccountApplication application) {
		return new AccountApplicationSummary(
				application.getId(),
				application.getApplicant().getId(),
				application.getFullName(),
				application.getEmail(),
				application.getAccountType(),
				application.getStatus(),
				application.getSubmittedAt(),
				application.getReviewedAt(),
				application.getReviewedBy());
	}

	private AccountApplicationResponse.HistoryEntry toHistoryEntry(AccountApplicationHistory history) {
		return new AccountApplicationResponse.HistoryEntry(
				history.getStatus(), history.getActorEmail(), history.getNote(), history.getChangedAt());
	}

	private static AccountApplicationStatus parseStatus(String status) {
		if (status == null || status.isBlank()) return null;
		try {
			return AccountApplicationStatus.valueOf(status.toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException exception) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported application status.");
		}
	}

	private static String blankToEmpty(String value) {
		return value == null ? "" : value.trim();
	}

	private static String maskPan(String pan) {
		return pan.length() <= 4 ? "****" : pan.substring(0, 2) + "******" + pan.substring(pan.length() - 2);
	}

	private static String maskAadhaar(String aadhaar) {
		return "********" + aadhaar.substring(aadhaar.length() - 4);
	}

}
