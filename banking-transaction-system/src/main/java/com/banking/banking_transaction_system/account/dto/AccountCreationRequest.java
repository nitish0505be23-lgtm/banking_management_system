package com.banking.banking_transaction_system.account.dto;

import com.banking.banking_transaction_system.account.enums.AccountType;

import jakarta.validation.constraints.NotNull;

public record AccountCreationRequest(@NotNull AccountType accountType) {
}
