package com.banking.banking_transaction_system.transaction.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import com.banking.banking_transaction_system.account.entity.Account;
import com.banking.banking_transaction_system.transaction.enums.AccountTransactionType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import org.hibernate.annotations.Check;

@Entity
@Table(name = "account_transactions", indexes = {
		@Index(name = "ix_account_transactions_from", columnList = "from_account_id, created_at"),
		@Index(name = "ix_account_transactions_to", columnList = "to_account_id, created_at")
}, uniqueConstraints = {
		@UniqueConstraint(name = "uk_account_transactions_transaction_id", columnNames = "transaction_id")
})
@Check(name = "ck_account_transactions_valid",
		constraints = "amount > 0 AND transaction_type IN ('DEPOSIT', 'WITHDRAWAL', 'TRANSFER') "
				+ "AND ((transaction_type = 'DEPOSIT' AND from_account_id IS NULL AND to_account_id IS NOT NULL) "
				+ "OR (transaction_type = 'WITHDRAWAL' AND from_account_id IS NOT NULL AND to_account_id IS NULL) "
				+ "OR (transaction_type = 'TRANSFER' AND from_account_id IS NOT NULL "
				+ "AND to_account_id IS NOT NULL AND from_account_id <> to_account_id))")
public class AccountTransaction {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotNull
	@Column(name = "transaction_id", nullable = false, length = 64)
	private String transactionId;

	@NotNull
	@Enumerated(EnumType.STRING)
	@Column(name = "transaction_type", nullable = false, length = 16)
	private AccountTransactionType type;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "from_account_id", foreignKey = @ForeignKey(name = "fk_transactions_from_account"))
	private Account fromAccount;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "to_account_id", foreignKey = @ForeignKey(name = "fk_transactions_to_account"))
	private Account toAccount;

	@NotNull
	@DecimalMin("0.01")
	@Digits(integer = 17, fraction = 2)
	@Column(nullable = false, precision = 19, scale = 2)
	private BigDecimal amount;

	@NotNull
	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	protected AccountTransaction() {
	}

	public AccountTransaction(
			AccountTransactionType type,
			Account fromAccount,
			Account toAccount,
			BigDecimal amount) {
		this(type, fromAccount, toAccount, amount, UUID.randomUUID().toString());
	}

	public AccountTransaction(
			AccountTransactionType type,
			Account fromAccount,
			Account toAccount,
			BigDecimal amount,
			String transactionId) {
		this.type = type;
		this.transactionId = transactionId;
		this.fromAccount = fromAccount;
		this.toAccount = toAccount;
		this.amount = amount;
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

	public String getTransactionId() {
		return transactionId;
	}

	public AccountTransactionType getType() {
		return type;
	}

	public Account getFromAccount() {
		return fromAccount;
	}

	public Account getToAccount() {
		return toAccount;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}
}
