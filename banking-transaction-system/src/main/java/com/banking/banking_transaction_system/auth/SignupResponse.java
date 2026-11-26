package com.banking.banking_transaction_system.auth;

import com.banking.banking_transaction_system.account.dto.AccountResponseDTO;
import com.banking.banking_transaction_system.user.UserEntity;

public record SignupResponse(
		Long id,
		String fullName,
		String email,
		AccountResponseDTO account) {

	public static SignupResponse from(UserEntity user, AccountResponseDTO account) {
		return new SignupResponse(user.getId(), user.getFullName(), user.getEmail(), account);
	}
}
