package com.banking.banking_transaction_system.admin.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.banking.banking_transaction_system.account.entity.Account;
import com.banking.banking_transaction_system.account.enums.AccountStatus;
import com.banking.banking_transaction_system.account.enums.AccountType;
import com.banking.banking_transaction_system.account.repository.AccountRepository;
import com.banking.banking_transaction_system.admin.audit.entity.AdminAuditLog;
import com.banking.banking_transaction_system.admin.audit.repository.AdminAuditLogRepository;
import com.banking.banking_transaction_system.auth.dto.AuthResponse;
import com.banking.banking_transaction_system.transaction.entity.AccountTransaction;
import com.banking.banking_transaction_system.transaction.entity.FailedTransaction;
import com.banking.banking_transaction_system.transaction.enums.AccountTransactionType;
import com.banking.banking_transaction_system.transaction.repository.AccountTransactionRepository;
import com.banking.banking_transaction_system.transaction.repository.FailedTransactionRepository;
import com.banking.banking_transaction_system.user.entity.UserEntity;
import com.banking.banking_transaction_system.user.repository.UserRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminManagementService {

	private final UserRepository userRepository;
	private final AccountRepository accountRepository;
	private final AccountTransactionRepository transactionRepository;
	private final FailedTransactionRepository failedTransactionRepository;
	private final AdminAuditLogRepository auditRepository;
	private final AdminAccessService adminAccess;
	private final PasswordEncoder passwordEncoder;

	public AdminManagementService(
			UserRepository userRepository,
			AccountRepository accountRepository,
			AccountTransactionRepository transactionRepository,
			FailedTransactionRepository failedTransactionRepository,
			AdminAuditLogRepository auditRepository,
			AdminAccessService adminAccess,
			PasswordEncoder passwordEncoder) {
		this.userRepository = userRepository;
		this.accountRepository = accountRepository;
		this.transactionRepository = transactionRepository;
		this.failedTransactionRepository = failedTransactionRepository;
		this.auditRepository = auditRepository;
		this.adminAccess = adminAccess;
		this.passwordEncoder = passwordEncoder;
	}

	@Transactional(readOnly = true)
	public Page<UserView> users(String search, String status, Pageable pageable) {
		Boolean enabled = switch (status == null ? "" : status.toUpperCase(Locale.ROOT)) {
			case "ACTIVE" -> true;
			case "SUSPENDED", "INACTIVE" -> false;
			case "" -> null;
			default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported user status.");
		};
		return userRepository.searchAdminUsers(blankToNull(search), enabled, pageable)
				.map(user -> new UserView(
						user.getId(),
						user.getFullName(),
						user.getEmail(),
						adminAccess.isAdmin(user.getEmail()) ? "ADMIN" : "USER",
						user.isEnabled() ? "ACTIVE" : "SUSPENDED",
						user.getCreatedAt(),
						accountRepository.countByCustomer_Id(user.getId())));
	}

	@Transactional
	public UserView updateUserStatus(Long userId, boolean enabled, UserEntity actor) {
		UserEntity target = userRepository.findById(userId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
		if (target.getId().equals(actor.getId()) || adminAccess.isAdmin(target.getEmail())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Administrator accounts cannot be suspended here.");
		}
		target.setEnabled(enabled);
		auditRepository.save(new AdminAuditLog(
				actor.getEmail(),
				enabled ? "USER_ACTIVATED" : "USER_SUSPENDED",
				"USER",
				userId.toString(),
				(enabled ? "Activated " : "Suspended ") + target.getEmail()));
		return new UserView(target.getId(), target.getFullName(), target.getEmail(), "USER",
				enabled ? "ACTIVE" : "SUSPENDED", target.getCreatedAt(),
				accountRepository.countByCustomer_Id(userId));
	}

	@Transactional(readOnly = true)
	public UserDetailView userDetail(Long userId) {
		UserEntity user = userRepository.findById(userId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
		List<AccountView> accounts = accountRepository
				.findAllByCustomer_IdOrderByCreatedAtDescIdDesc(userId).stream()
				.map(this::toAccountView)
				.toList();
		Map<Long, AccountView> accountsById = accounts.stream()
				.collect(Collectors.toMap(AccountView::id, Function.identity()));
		List<TransactionView> transactions = accounts.stream()
				.flatMap(account -> transactionRepository
						.findByFromAccount_IdOrToAccount_IdOrderByCreatedAtDesc(account.id(), account.id()).stream())
				.distinct()
				.map(this::toTransactionView)
				.toList();
		List<TransactionView> completeHistory = new ArrayList<>(transactions);
		completeHistory.addAll(failedTransactionRepository.findAllByCustomerId(userId).stream()
				.map(failure -> toCustomerFailedTransactionView(failure, accountsById))
				.toList());
		completeHistory.sort(Comparator.comparing(TransactionView::timestamp).reversed());
		return new UserDetailView(
				new UserView(user.getId(), user.getFullName(), user.getEmail(),
						adminAccess.isAdmin(user.getEmail()) ? "ADMIN" : "USER",
						user.isEnabled() ? "ACTIVE" : "SUSPENDED", user.getCreatedAt(), accounts.size()),
				accounts,
				completeHistory);
	}

	@Transactional(readOnly = true)
	public Page<AccountView> accounts(
			String search, String status, String type, Pageable pageable) {
		AccountStatus accountStatus = parseEnum(AccountStatus.class, status, "account status");
		AccountType accountType = parseEnum(AccountType.class, type, "account type");
		return accountRepository.searchAdminAccounts(
						blankToNull(search), accountStatus, accountType, pageable)
				.map(this::toAccountView);
	}

	@Transactional
	public AccountView updateAccountStatus(Long accountId, AccountStatus status, UserEntity actor) {
		if (status != AccountStatus.ACTIVE && status != AccountStatus.BLOCKED) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Accounts can only be activated or frozen.");
		}
		Account account = accountRepository.findByIdForUpdate(accountId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found."));
		if (account.getStatus() == AccountStatus.CLOSED) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Closed accounts cannot be reactivated or frozen.");
		}
		account.setStatus(status);
		auditRepository.save(new AdminAuditLog(
				actor.getEmail(),
				status == AccountStatus.BLOCKED ? "ACCOUNT_FROZEN" : "ACCOUNT_UNFROZEN",
				"ACCOUNT",
				accountId.toString(),
				(status == AccountStatus.BLOCKED ? "Froze " : "Unfroze ")
						+ account.getAccountNumber()));
		return toAccountView(account);
	}

	@Transactional(readOnly = true)
	public TransactionViews transactions(
			String search,
			String type,
			String status,
			LocalDate from,
			LocalDate to,
			Pageable pageable) {
		AccountTransactionType transactionType = parseEnum(AccountTransactionType.class, type, "transaction type");
		String outcome = status == null || status.isBlank() ? "" : status.toUpperCase(Locale.ROOT);
		if (!outcome.isEmpty() && !outcome.equals("SUCCESS") && !outcome.equals("FAILED")) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported transaction status.");
		}
		LocalDateTime fromDate = from == null ? LocalDate.of(1, 1, 1).atStartOfDay() : from.atStartOfDay();
		LocalDateTime toDate = to == null ? LocalDate.of(9999, 12, 31).plusDays(1).atStartOfDay()
				: to.plusDays(1).atStartOfDay();
		Page<AccountTransaction> successful = outcome.equals("FAILED")
				? Page.empty(pageable)
				: transactionRepository.searchAdminTransactions(
						blankToNull(search), transactionType, fromDate, toDate, pageable);
		Page<FailedTransaction> failed = outcome.equals("SUCCESS")
				? Page.empty(pageable)
				: failedTransactionRepository.searchAdminFailures(
						blankToNull(search), transactionType, fromDate, toDate, pageable);
		return new TransactionViews(
				successful.map(this::toTransactionView),
				failed.map(this::toFailedTransactionView));
	}

	@Transactional(readOnly = true)
	public List<TransactionView> accountTransactions(Long accountId) {
		if (!accountRepository.existsById(accountId)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found.");
		}
		return transactionRepository.findByFromAccount_IdOrToAccount_IdOrderByCreatedAtDesc(accountId, accountId)
				.stream().map(this::toTransactionView).toList();
	}

	@Transactional(readOnly = true)
	public Page<AuditView> auditLogs(String search, Pageable pageable) {
		return auditRepository.search(blankToNull(search), pageable).map(log ->
				new AuditView(log.getId(), log.getActorEmail(), log.getAction(), log.getEntityType(),
						log.getEntityId(), log.getDescription(), log.getCreatedAt()));
	}

	@Transactional(readOnly = true)
	public AnalyticsView analytics(int days, int minimumTransactions) {
		int range = Math.min(90, Math.max(7, days));
		LocalDate today = LocalDate.now();
		LocalDate start = today.minusDays(range - 1L);
		LocalDateTime startTime = start.atStartOfDay();
		LocalDateTime endTime = today.plusDays(1).atStartOfDay();
		Instant since = startTime.atZone(ZoneId.systemDefault()).toInstant();
		Map<LocalDate, AccountTransactionRepository.DailyTransactionProjection> activity =
				transactionRepository.dailyActivitySince(startTime).stream().collect(Collectors.toMap(
						AccountTransactionRepository.DailyTransactionProjection::getDay, Function.identity()));
		Map<LocalDate, UserRepository.DailyRegistrationProjection> registrations =
				userRepository.dailyRegistrationsSince(since).stream().collect(Collectors.toMap(
						UserRepository.DailyRegistrationProjection::getDay, Function.identity()));
		Map<LocalDate, AccountRepository.DailyAccountProjection> openings =
				accountRepository.dailyAccountsSince(startTime).stream().collect(Collectors.toMap(
						AccountRepository.DailyAccountProjection::getDay, Function.identity()));
		var daysView = new ArrayList<AnalyticsDay>();
		for (int offset = range - 1; offset >= 0; offset--) {
			LocalDate date = today.minusDays(offset);
			var transactionMetric = activity.get(date);
			var registrationMetric = registrations.get(date);
			var accountMetric = openings.get(date);
			daysView.add(new AnalyticsDay(
					date,
					registrationMetric == null ? 0 : registrationMetric.getRecordCount(),
					accountMetric == null ? 0 : accountMetric.getRecordCount(),
					transactionMetric == null ? 0 : transactionMetric.getTransactionCount(),
					transactionMetric == null ? java.math.BigDecimal.ZERO : transactionMetric.getVolume()));
		}
		Map<LocalDate, AccountTransactionRepository.DailyTransactionAmountProjection> transactionAmounts =
				transactionRepository.dailyAmountsByType(startTime, endTime).stream().collect(Collectors.toMap(
						AccountTransactionRepository.DailyTransactionAmountProjection::getDay, Function.identity()));
		var dailyAmountsByType = new ArrayList<DailyTransactionAmounts>();
		for (int offset = range - 1; offset >= 0; offset--) {
			LocalDate date = today.minusDays(offset);
			var amounts = transactionAmounts.get(date);
			dailyAmountsByType.add(new DailyTransactionAmounts(
					date,
					amounts == null ? java.math.BigDecimal.ZERO : amounts.getDepositAmount(),
					amounts == null ? java.math.BigDecimal.ZERO : amounts.getWithdrawalAmount(),
					amounts == null ? java.math.BigDecimal.ZERO : amounts.getTransferAmount()));
		}

		var topAccounts = transactionRepository.findAccountsWithMoreThanTransactions(
						0, PageRequest.of(0, 10)).stream()
				.map(this::toAccountTransactionCount)
				.toList();
		var accountsOverThreshold = transactionRepository.findAccountsWithMoreThanTransactions(
						minimumTransactions, Pageable.unpaged()).stream()
				.map(this::toAccountTransactionCount)
				.toList();
		var failuresByReason = failedTransactionRepository.countFailuresByReason().stream()
				.map(failure -> new FailedTransactionsByReason(
						failure.getReason(), failure.getDescription(), failure.getTransactionCount()))
				.toList();
		return new AnalyticsView(
				range,
				minimumTransactions,
				daysView,
				topAccounts,
				failuresByReason,
				dailyAmountsByType,
				accountsOverThreshold);
	}

	private AccountTransactionCount toAccountTransactionCount(
			AccountTransactionRepository.AccountTransactionCountProjection account) {
		return new AccountTransactionCount(
				account.getAccountId(),
				account.getAccountNumber(),
				account.getHolder(),
				account.getTransactionCount(),
				account.getTransactionVolume());
	}

	@Transactional
	public void changePassword(UserEntity admin, String currentPassword, String newPassword) {
		if (!passwordEncoder.matches(currentPassword, admin.getPassword())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect.");
		}
		if (newPassword == null || newPassword.length() < 8 || newPassword.length() > 72) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "New password must be between 8 and 72 characters.");
		}
		admin.setPasswordHash(passwordEncoder.encode(newPassword));
		userRepository.save(admin);
		auditRepository.save(new AdminAuditLog(
				admin.getEmail(), "PASSWORD_CHANGED", "ADMIN", admin.getId().toString(),
				"Administrator changed their password."));
	}

	public AuthResponse profile(UserEntity admin) {
		return AuthResponse.from(admin, true);
	}

	private AccountView toAccountView(Account account) {
		return new AccountView(
				account.getId(),
				account.getAccountNumber(),
				account.getCustomer().getId(),
				account.getCustomer().getFullName(),
				account.getCustomer().getEmail(),
				account.getAccountType().name(),
				account.getBalance(),
				account.getStatus().name(),
				account.getCreatedAt());
	}

	private TransactionView toTransactionView(AccountTransaction transaction) {
		Account from = transaction.getFromAccount();
		Account to = transaction.getToAccount();
		return new TransactionView(
				transaction.getTransactionId(),
				transaction.getType().name(),
				from == null ? null : from.getAccountNumber(),
				to == null ? null : to.getAccountNumber(),
				from == null ? null : from.getCustomer().getFullName(),
				to == null ? null : to.getCustomer().getFullName(),
				transaction.getAmount(),
				transaction.getCreatedAt(),
				"SUCCESS",
				null);
	}

	private TransactionView toFailedTransactionView(FailedTransaction failure) {
		return new TransactionView(
				failure.getTransactionId() == null ? "failed-" + failure.getId() : failure.getTransactionId(),
				failure.getTransactionType().name(),
				null,
				failure.getDestinationAccountNumber(),
				null,
				null,
				failure.getAmount(),
				failure.getAttemptedAt(),
				"FAILED",
				failure.getFailureReason());
	}

	private TransactionView toCustomerFailedTransactionView(
			FailedTransaction failure,
			Map<Long, AccountView> accountsById) {
		AccountView from = accountsById.get(failure.getFromAccountId());
		AccountView to = accountsById.get(failure.getToAccountId());
		return new TransactionView(
				failure.getTransactionId() == null ? "failed-" + failure.getId() : failure.getTransactionId(),
				failure.getTransactionType().name(),
				from == null ? null : from.accountNumber(),
				to == null ? failure.getDestinationAccountNumber() : to.accountNumber(),
				from == null ? null : from.holder(),
				to == null ? null : to.holder(),
				failure.getAmount(),
				failure.getAttemptedAt(),
				"FAILED",
				failure.getFailureReason());
	}

	private static <T extends Enum<T>> T parseEnum(Class<T> type, String value, String label) {
		if (value == null || value.isBlank()) return null;
		try {
			return Enum.valueOf(type, value.toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException exception) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported " + label + ".");
		}
	}

	private static String blankToNull(String value) {
		return value == null ? "" : value.trim();
	}

	public record UserView(
			Long id, String fullName, String email, String role, String status, Instant registeredAt, long accounts) {
	}

	public record UserDetailView(UserView user, java.util.List<AccountView> accounts,
			java.util.List<TransactionView> transactions) {
	}

	public record AccountView(
			Long id, String accountNumber, Long userId, String holder, String email,
			String type, java.math.BigDecimal balance, String status, LocalDateTime openedAt) {
	}

	public record TransactionViews(Page<TransactionView> successful, Page<TransactionView> failed) {
	}

	public record TransactionView(
			String id, String type, String senderAccount, String receiverAccount, String sender,
			String receiver, java.math.BigDecimal amount, LocalDateTime timestamp, String status, String reason) {
	}

	public record AuditView(
			Long id, String actor, String action, String entityType, String entityId,
			String description, Instant timestamp) {
	}

	public record AnalyticsView(
			int days,
			int minimumTransactions,
			java.util.List<AnalyticsDay> daily,
			java.util.List<AccountTransactionCount> topAccounts,
			java.util.List<FailedTransactionsByReason> failuresByReason,
			java.util.List<DailyTransactionAmounts> dailyAmountsByType,
			java.util.List<AccountTransactionCount> accountsOverThreshold) {
	}

	public record AnalyticsDay(
			LocalDate date, long newUsers, long newAccounts, long transactions, java.math.BigDecimal volume) {
	}

	public record AccountTransactionCount(
			Long accountId,
			String accountNumber,
			String holder,
			long transactionCount,
			java.math.BigDecimal transactionVolume) {
	}

	public record FailedTransactionsByReason(String reason, String description, long transactionCount) {
	}

	public record DailyTransactionAmounts(
			LocalDate date,
			java.math.BigDecimal depositAmount,
			java.math.BigDecimal withdrawalAmount,
			java.math.BigDecimal transferAmount) {
	}
}
