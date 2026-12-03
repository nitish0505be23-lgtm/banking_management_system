package com.banking.banking_transaction_system.account.application.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import com.banking.banking_transaction_system.account.application.enums.AccountApplicationStatus;
import com.banking.banking_transaction_system.account.enums.AccountType;
import com.banking.banking_transaction_system.user.entity.UserEntity;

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
@Table(name = "account_applications", indexes = {
		@Index(name = "ix_account_applications_status_submitted", columnList = "status, submitted_at"),
		@Index(name = "ix_account_applications_user_submitted", columnList = "applicant_id, submitted_at")
}, uniqueConstraints = {
		@UniqueConstraint(name = "uk_account_applications_active_applicant", columnNames = "active_applicant_id")
})
public class AccountApplication {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "applicant_id", nullable = false)
	private UserEntity applicant;

	@Column(name = "active_applicant_id")
	private Long activeApplicantId;

	@Column(name = "full_name", nullable = false, length = 120)
	private String fullName;

	@Column(nullable = false, length = 254)
	private String email;

	@Column(name = "date_of_birth", nullable = false)
	private LocalDate dateOfBirth;

	@Column(name = "phone_number", nullable = false, length = 20)
	private String phoneNumber;

	@Column(name = "residential_address", nullable = false, length = 500)
	private String residentialAddress;

	@Column(name = "pan_ciphertext", nullable = false, length = 256)
	private String panCiphertext;

	@Column(name = "aadhaar_ciphertext", nullable = false, length = 256)
	private String aadhaarCiphertext;

	@Enumerated(EnumType.STRING)
	@Column(name = "account_type", nullable = false, length = 16)
	private AccountType accountType;

	@Column(nullable = false, length = 100)
	private String occupation;

	@Column(name = "annual_income", nullable = false, precision = 19, scale = 2)
	private BigDecimal annualIncome;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 24)
	private AccountApplicationStatus status;

	@Column(name = "submitted_at", nullable = false, updatable = false)
	private Instant submittedAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Column(name = "reviewed_at")
	private Instant reviewedAt;

	@Column(name = "reviewed_by", length = 254)
	private String reviewedBy;

	@Column(name = "rejection_reason", length = 500)
	private String rejectionReason;

	protected AccountApplication() {
	}

	public AccountApplication(
			UserEntity applicant,
			String fullName,
			String email,
			LocalDate dateOfBirth,
			String phoneNumber,
			String residentialAddress,
			String panCiphertext,
			String aadhaarCiphertext,
			AccountType accountType,
			String occupation,
			BigDecimal annualIncome) {
		this.applicant = applicant;
		this.activeApplicantId = applicant.getId();
		this.fullName = fullName;
		this.email = email;
		this.dateOfBirth = dateOfBirth;
		this.phoneNumber = phoneNumber;
		this.residentialAddress = residentialAddress;
		this.panCiphertext = panCiphertext;
		this.aadhaarCiphertext = aadhaarCiphertext;
		this.accountType = accountType;
		this.occupation = occupation;
		this.annualIncome = annualIncome;
		this.status = AccountApplicationStatus.PENDING;
	}

	@PrePersist
	void initializeTimestamps() {
		Instant now = Instant.now();
		if (submittedAt == null) submittedAt = now;
		if (updatedAt == null) updatedAt = now;
	}

	@PreUpdate
	void updateTimestamp() {
		updatedAt = Instant.now();
	}

	public void markUnderReview(String adminEmail) {
		requireReviewable();
		status = AccountApplicationStatus.UNDER_REVIEW;
		reviewedBy = adminEmail;
		reviewedAt = Instant.now();
		rejectionReason = null;
	}

	public void approve(String adminEmail) {
		requireReviewable();
		status = AccountApplicationStatus.APPROVED;
		activeApplicantId = null;
		reviewedBy = adminEmail;
		reviewedAt = Instant.now();
		rejectionReason = null;
	}

	public void reject(String adminEmail, String reason) {
		requireReviewable();
		status = AccountApplicationStatus.REJECTED;
		activeApplicantId = null;
		reviewedBy = adminEmail;
		reviewedAt = Instant.now();
		rejectionReason = reason;
	}

	public void cancel() {
		requireReviewable();
		status = AccountApplicationStatus.CANCELLED;
		activeApplicantId = null;
	}

	private void requireReviewable() {
		if (status != AccountApplicationStatus.PENDING && status != AccountApplicationStatus.UNDER_REVIEW) {
			throw new IllegalStateException("Only pending applications can be reviewed.");
		}
	}

	public Long getId() { return id; }
	public UserEntity getApplicant() { return applicant; }
	public String getFullName() { return fullName; }
	public String getEmail() { return email; }
	public LocalDate getDateOfBirth() { return dateOfBirth; }
	public String getPhoneNumber() { return phoneNumber; }
	public String getResidentialAddress() { return residentialAddress; }
	public String getPanCiphertext() { return panCiphertext; }
	public String getAadhaarCiphertext() { return aadhaarCiphertext; }
	public AccountType getAccountType() { return accountType; }
	public String getOccupation() { return occupation; }
	public BigDecimal getAnnualIncome() { return annualIncome; }
	public AccountApplicationStatus getStatus() { return status; }
	public Instant getSubmittedAt() { return submittedAt; }
	public Instant getUpdatedAt() { return updatedAt; }
	public Instant getReviewedAt() { return reviewedAt; }
	public String getReviewedBy() { return reviewedBy; }
	public String getRejectionReason() { return rejectionReason; }
}
