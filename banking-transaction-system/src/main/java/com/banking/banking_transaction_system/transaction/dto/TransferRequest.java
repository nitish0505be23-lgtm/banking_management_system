package com.banking.banking_transaction_system.transaction.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TransferRequest(
		@NotNull Long sourceAccountId,
		@NotBlank @Size(max = 20) String destinationAccountNumber,
		@NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal amount,
		@Size(max = 64) String transactionId) {
}
