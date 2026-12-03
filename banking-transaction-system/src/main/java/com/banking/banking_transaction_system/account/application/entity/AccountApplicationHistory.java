package com.banking.banking_transaction_system.account.application.entity;

import java.time.Instant;

import com.banking.banking_transaction_system.account.application.enums.AccountApplicationStatus;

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
@Table(name = "account_application_history")
public class AccountApplicationHistory {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "application_id", nullable = false)
	private AccountApplication application;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 24)
	private AccountApplicationStatus status;

	@Column(name = "actor_email", nullable = false, length = 254)
	private String actorEmail;

	@Column(length = 500)
	private String note;

	@Column(name = "changed_at", nullable = false, updatable = false)
	private Instant changedAt;

	protected AccountApplicationHistory() {
	}

	public AccountApplicationHistory(
			AccountApplication application, AccountApplicationStatus status, String actorEmail, String note) {
		this.application = application;
		this.status = status;
		this.actorEmail = actorEmail;
		this.note = note;
	}

	@PrePersist
	void setChangedAt() {
		if (changedAt == null) changedAt = Instant.now();
	}

	public Long getId() { return id; }
	public AccountApplicationStatus getStatus() { return status; }
	public String getActorEmail() { return actorEmail; }
	public String getNote() { return note; }
	public Instant getChangedAt() { return changedAt; }
}
