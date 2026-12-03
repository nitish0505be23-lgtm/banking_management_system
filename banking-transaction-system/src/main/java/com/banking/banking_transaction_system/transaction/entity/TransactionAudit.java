package com.banking.banking_transaction_system.transaction.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.banking.banking_transaction_system.transaction.enums.AccountTransactionType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;

import org.hibernate.annotations.Check;

@Entity
@Table(name = "transaction_audit", indexes = {
		@Index(name = "ix_transaction_audit_customer_created", columnList = "customer_id, created_at")
})
@Check(name = "ck_transaction_audit_result", constraints = "result = 'SUCCESS'")
public class TransactionAudit {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotNull
	@Column(name = "customer_id", nullable = false)
	private Long customerId;

	@NotNull
	@Column(name = "account_transaction_id", nullable = false)
	private Long accountTransactionId;

	@NotNull
	@Enumerated(EnumType.STRING)
	@Column(name = "transaction_type", nullable = false, length = 16)
	private AccountTransactionType transactionType;

	@Column(name = "from_account_id")
	private Long fromAccountId;

	@Column(name = "to_account_id")
	private Long toAccountId;

	@NotNull
	@Column(nullable = false, precision = 19, scale = 2)
	private BigDecimal amount;

	@NotNull
	@Column(nullable = false, length = 16)
	private String result;

	@NotNull
	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	protected TransactionAudit() {
	}

	public TransactionAudit(
			Long customerId,
			AccountTransaction transaction,
			AccountTransactionType transactionType,
			Long fromAccountId,
			Long toAccountId) {
		this.customerId = customerId;
		this.accountTransactionId = transaction.getId();
		this.transactionType = transactionType;
		this.fromAccountId = fromAccountId;
		this.toAccountId = toAccountId;
		this.amount = transaction.getAmount();
		this.result = "SUCCESS";
	}

	@PrePersist
	void setCreatedAt() {
		if (createdAt == null) {
			createdAt = LocalDateTime.now();
		}
	}

	public Long getId() {
		return id;
	}

	public Long getCustomerId() {
		return customerId;
	}

	public Long getAccountTransactionId() {
		return accountTransactionId;
	}

	public AccountTransactionType getTransactionType() {
		return transactionType;
	}

	public Long getFromAccountId() {
		return fromAccountId;
	}

	public Long getToAccountId() {
		return toAccountId;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public String getResult() {
		return result;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}
}
