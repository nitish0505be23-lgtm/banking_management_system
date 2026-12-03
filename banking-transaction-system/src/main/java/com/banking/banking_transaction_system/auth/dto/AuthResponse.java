package com.banking.banking_transaction_system.auth.dto;

import com.banking.banking_transaction_system.user.entity.UserEntity;

public record AuthResponse(Long id, String fullName, String email, String role) {

	public static AuthResponse from(UserEntity user, boolean admin) {
		return new AuthResponse(user.getId(), user.getFullName(), user.getEmail(), admin ? "ADMIN" : "USER");
	}
}
