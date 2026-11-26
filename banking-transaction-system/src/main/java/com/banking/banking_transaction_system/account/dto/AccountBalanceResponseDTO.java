package com.banking.banking_transaction_system.account.dto;

import java.math.BigDecimal;

public record AccountBalanceResponseDTO(String accountNumber, BigDecimal balance) {
}
