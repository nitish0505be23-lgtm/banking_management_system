package com.banking.banking_transaction_system.account.application.entity;

import java.time.Instant;

import com.banking.banking_transaction_system.account.application.enums.AccountClosureStatus;
import com.banking.banking_transaction_system.account.entity.Account;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "account_closure_requests", indexes = {
		@Index(name = "ix_closure_requests_status_requested", columnList = "status, requested_at")
}, uniqueConstraints = {
		@UniqueConstraint(name = "uk_closure_requests_active_account", columnNames = "active_account_id")
})
public class AccountClosureRequest {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "account_id", nullable = false)
	private Account account;

	@Column(name = "active_account_id")
	private Long activeAccountId;

	@Column(nullable = false, length = 500)
	private String reason;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private AccountClosureStatus status;

	@Column(name = "requested_at", nullable = false, updatable = false)
	private Instant requestedAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Column(name = "reviewed_at")
	private Instant reviewedAt;

	@Column(name = "reviewed_by", length = 254)
	private String reviewedBy;

	@Column(name = "rejection_reason", length = 500)
	private String rejectionReason;

	protected AccountClosureRequest() {
	}

	public AccountClosureRequest(Account account, String reason) {
		this.account = account;
		this.activeAccountId = account.getId();
		this.reason = reason;
		this.status = AccountClosureStatus.PENDING;
	}

	@PrePersist
	void initializeTimestamps() {
		Instant now = Instant.now();
		if (requestedAt == null) requestedAt = now;
		if (updatedAt == null) updatedAt = now;
	}

	@PreUpdate
	void updateTimestamp() {
		updatedAt = Instant.now();
	}

	public void approve(String adminEmail) {
		requirePending();
		status = AccountClosureStatus.APPROVED;
		activeAccountId = null;
		reviewedBy = adminEmail;
		reviewedAt = Instant.now();
		rejectionReason = null;
	}

	public void reject(String adminEmail, String rejectionReason) {
		requirePending();
		status = AccountClosureStatus.REJECTED;
		activeAccountId = null;
		reviewedBy = adminEmail;
		reviewedAt = Instant.now();
		this.rejectionReason = rejectionReason;
	}

	private void requirePending() {
		if (status != AccountClosureStatus.PENDING) {
			throw new IllegalStateException("Only pending closure requests can be reviewed.");
		}
	}

	public Long getId() { return id; }
	public Account getAccount() { return account; }
	public String getReason() { return reason; }
	public AccountClosureStatus getStatus() { return status; }
	public Instant getRequestedAt() { return requestedAt; }
	public Instant getReviewedAt() { return reviewedAt; }
	public String getReviewedBy() { return reviewedBy; }
	public String getRejectionReason() { return rejectionReason; }
}
