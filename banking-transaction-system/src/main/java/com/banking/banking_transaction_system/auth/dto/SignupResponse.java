package com.banking.banking_transaction_system.auth.dto;

import com.banking.banking_transaction_system.user.entity.UserEntity;

public record SignupResponse(
		Long id,
		String fullName,
		String email,
		String role) {

	public static SignupResponse from(UserEntity user) {
		return new SignupResponse(user.getId(), user.getFullName(), user.getEmail(), "USER");
	}
}
