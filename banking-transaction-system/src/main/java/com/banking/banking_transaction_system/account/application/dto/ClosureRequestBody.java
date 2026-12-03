package com.banking.banking_transaction_system.account.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClosureRequestBody(@NotBlank @Size(max = 500) String reason) {
}
