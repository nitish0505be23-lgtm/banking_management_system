package com.banking.banking_transaction_system.account.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.banking.banking_transaction_system.account.enums.AccountType;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AccountApplicationRequest(
		@NotNull @Past LocalDate dateOfBirth,
		@NotBlank @Pattern(regexp = "^\\+?[1-9][0-9]{9,14}$") String phoneNumber,
		@NotBlank @Size(max = 500) String residentialAddress,
		@NotBlank @Pattern(regexp = "^[A-Za-z]{5}[0-9]{4}[A-Za-z]$") String panNumber,
		@NotBlank @Pattern(regexp = "^[2-9][0-9]{11}$") String aadhaarNumber,
		@NotNull AccountType accountType,
		@NotBlank @Size(max = 100) String occupation,
		@NotNull @DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal annualIncome) {
}
