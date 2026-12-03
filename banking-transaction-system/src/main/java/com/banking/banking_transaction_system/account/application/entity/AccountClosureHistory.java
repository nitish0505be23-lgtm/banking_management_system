package com.banking.banking_transaction_system.account.application.entity;

import java.time.Instant;

import com.banking.banking_transaction_system.account.application.enums.AccountClosureStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "account_closure_history")
public class AccountClosureHistory {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "closure_request_id", nullable = false)
	private AccountClosureRequest closureRequest;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private AccountClosureStatus status;

	@Column(name = "actor_email", nullable = false, length = 254)
	private String actorEmail;

	@Column(length = 500)
	private String note;

	@Column(name = "changed_at", nullable = false, updatable = false)
	private Instant changedAt;

	protected AccountClosureHistory() {
	}

	public AccountClosureHistory(
			AccountClosureRequest closureRequest, AccountClosureStatus status, String actorEmail, String note) {
		this.closureRequest = closureRequest;
		this.status = status;
		this.actorEmail = actorEmail;
		this.note = note;
	}

	@PrePersist
	void setChangedAt() {
		if (changedAt == null) changedAt = Instant.now();
	}

	public Long getId() { return id; }
	public AccountClosureStatus getStatus() { return status; }
	public String getActorEmail() { return actorEmail; }
	public String getNote() { return note; }
	public Instant getChangedAt() { return changedAt; }
}
