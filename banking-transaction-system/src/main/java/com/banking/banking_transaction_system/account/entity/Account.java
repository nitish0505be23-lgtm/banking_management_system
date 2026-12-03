package com.banking.banking_transaction_system.account.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.banking.banking_transaction_system.account.application.entity.AccountApplication;
import com.banking.banking_transaction_system.account.enums.AccountStatus;
import com.banking.banking_transaction_system.account.enums.AccountType;
import com.banking.banking_transaction_system.account.exception.InsufficientFundsException;
import com.banking.banking_transaction_system.user.entity.UserEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.hibernate.annotations.Check;

@Entity
@Table(name = "accounts", uniqueConstraints = {
		@UniqueConstraint(name = "uk_accounts_account_number", columnNames = "account_number")
})
@Check(name = "ck_accounts_valid_values",
		constraints = "balance >= 0 AND account_type IN ('SAVINGS', 'CURRENT') "
				+ "AND status IN ('ACTIVE', 'INACTIVE', 'BLOCKED', 'CLOSED')")
public class Account {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotBlank
	@Column(name = "account_number", nullable = false, length = 20)
	private String accountNumber;

	@NotNull
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "customer_id", nullable = false, foreignKey = @ForeignKey(name = "fk_accounts_customer"))
	private UserEntity customer;

	@NotNull
	@DecimalMin("0.00")
	@Digits(integer = 17, fraction = 2)
	@Column(nullable = false, precision = 19, scale = 2)
	private BigDecimal balance;

	@NotNull
	@Enumerated(EnumType.STRING)
	@Column(name = "account_type", nullable = false, length = 16)
	private AccountType accountType;

	@NotNull
	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private AccountStatus status;

	@jakarta.persistence.OneToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "application_id", unique = true)
	private AccountApplication application;

	@NotNull
	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@NotNull
	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	protected Account() {
	}

	public Account(String accountNumber, UserEntity customer) {
		this(accountNumber, customer, AccountType.SAVINGS);
	}

	public Account(String accountNumber, UserEntity customer, AccountType accountType) {
		this.accountNumber = accountNumber;
		this.customer = customer;
		this.balance = new BigDecimal("0.00");
		this.accountType = accountType;
		this.status = AccountStatus.ACTIVE;
	}

	@PrePersist
	void setCreationTimestamps() {
		LocalDateTime now = LocalDateTime.now();
		if (createdAt == null) {
			createdAt = now;
		}
		if (updatedAt == null) {
			updatedAt = now;
		}
	}

	@PreUpdate
	void setUpdatedAt() {
		updatedAt = LocalDateTime.now();
	}

	public Long getId() {
		return id;
	}

	public String getAccountNumber() {
		return accountNumber;
	}

	public UserEntity getCustomer() {
		return customer;
	}

	public BigDecimal getBalance() {
		return balance;
	}

	public AccountType getAccountType() {
		return accountType;
	}

	public AccountStatus getStatus() {
		return status;
	}

	public void setStatus(AccountStatus status) {
		this.status = status;
	}

	public void setApplication(AccountApplication application) {
		this.application = application;
	}

	public AccountApplication getApplication() {
		return application;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	public void credit(BigDecimal amount) {
		balance = balance.add(amount);
	}

	public void debit(BigDecimal amount) {
		if (balance.compareTo(amount) < 0) {
			throw new InsufficientFundsException();
		}
		balance = balance.subtract(amount);
	}
}
