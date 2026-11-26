package com.banking.banking_transaction_system.auth;

import com.banking.banking_transaction_system.user.UserEntity;

public record AuthResponse(Long id, String fullName, String email) {

	public static AuthResponse from(UserEntity user) {
		return new AuthResponse(user.getId(), user.getFullName(), user.getEmail());
	}
}
