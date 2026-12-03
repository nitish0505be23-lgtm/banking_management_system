package com.banking.banking_transaction_system.transaction.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.banking.banking_transaction_system.account.exception.AccountNotFoundException;
import com.banking.banking_transaction_system.account.exception.InsufficientFundsException;
import com.banking.banking_transaction_system.transaction.enums.AccountTransactionType;
import com.banking.banking_transaction_system.transaction.exception.DuplicateTransactionException;
import com.banking.banking_transaction_system.transaction.exception.InvalidBankingOperationException;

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

@Entity
@Table(name = "failed_transaction", indexes = {
		@Index(name = "ix_failed_transaction_customer_attempted", columnList = "customer_id, attempted_at")
})
public class FailedTransaction {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "customer_id")
	private Long customerId;

	@NotNull
	@Enumerated(EnumType.STRING)
	@Column(name = "transaction_type", nullable = false, length = 16)
	private AccountTransactionType transactionType;

	@Column(name = "transaction_id", length = 64)
	private String transactionId;

	@Column(name = "from_account_id")
	private Long fromAccountId;

	@Column(name = "to_account_id")
	private Long toAccountId;

	@Column(name = "destination_account_number", length = 20)
	private String destinationAccountNumber;

	@Column(precision = 19, scale = 2)
	private BigDecimal amount;

	@NotNull
	@Column(name = "exception_type", nullable = false, length = 255)
	private String exceptionType;

	@NotNull
	@Column(name = "failure_reason", nullable = false, length = 1000)
	private String failureReason;

	@NotNull
	@Column(name = "attempted_at", nullable = false, updatable = false)
	private LocalDateTime attemptedAt;

	protected FailedTransaction() {
	}

	public FailedTransaction(
			Long customerId,
			AccountTransactionType transactionType,
			String transactionId,
			Long fromAccountId,
			Long toAccountId,
			String destinationAccountNumber,
			BigDecimal amount,
			RuntimeException failure) {
		this.customerId = customerId;
		this.transactionType = transactionType;
		this.transactionId = transactionId;
		this.fromAccountId = fromAccountId;
		this.toAccountId = toAccountId;
		this.destinationAccountNumber = destinationAccountNumber;
		this.amount = amount;
		this.exceptionType = failure.getClass().getSimpleName();
		this.failureReason = safeFailureReason(failure);
	}

	@PrePersist
	void setAttemptedAt() {
		if (attemptedAt == null) {
			attemptedAt = LocalDateTime.now();
		}
	}

	private String safeFailureReason(RuntimeException failure) {
		if (failure instanceof AccountNotFoundException
				|| failure instanceof DuplicateTransactionException
				|| failure instanceof InsufficientFundsException
				|| failure instanceof InvalidBankingOperationException) {
			return failure.getMessage();
		}
		return "Transaction processing failed (" + failure.getClass().getSimpleName() + ").";
	}

	public Long getId() {
		return id;
	}

	public Long getCustomerId() {
		return customerId;
	}

	public AccountTransactionType getTransactionType() {
		return transactionType;
	}

	public String getTransactionId() {
		return transactionId;
	}

	public Long getFromAccountId() {
		return fromAccountId;
	}

	public Long getToAccountId() {
		return toAccountId;
	}

	public String getDestinationAccountNumber() {
		return destinationAccountNumber;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public String getExceptionType() {
		return exceptionType;
	}

	public String getFailureReason() {
		return failureReason;
	}

	public LocalDateTime getAttemptedAt() {
		return attemptedAt;
	}
}
