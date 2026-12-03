package com.banking.banking_transaction_system.auth;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.banking.banking_transaction_system.admin.service.AdminAccessService;
import com.banking.banking_transaction_system.auth.dto.SignupRequest;
import com.banking.banking_transaction_system.auth.exception.AdminEmailSignupException;
import com.banking.banking_transaction_system.auth.service.AuthService;
import com.banking.banking_transaction_system.user.entity.UserEntity;
import com.banking.banking_transaction_system.user.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthServiceRegistrationTest {

	private UserRepository userRepository;
	private PasswordEncoder passwordEncoder;
	private AdminAccessService adminAccess;
	private AuthService authService;

	@BeforeEach
	void setUp() {
		userRepository = mock(UserRepository.class);
		passwordEncoder = mock(PasswordEncoder.class);
		adminAccess = mock(AdminAccessService.class);
		authService = new AuthService(userRepository, passwordEncoder, adminAccess);
	}

	@Test
	void registersCustomerWithoutOpeningAnAccount() {
		SignupRequest request = new SignupRequest("Customer Name", "customer@example.com", "password123");
		when(userRepository.existsByEmailIgnoreCase("customer@example.com")).thenReturn(false);
		when(passwordEncoder.encode("password123")).thenReturn("encoded-password");
		when(userRepository.saveAndFlush(any(UserEntity.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		UserEntity registered = authService.register(request);

		org.junit.jupiter.api.Assertions.assertNotNull(registered);
		org.mockito.Mockito.verify(userRepository).saveAndFlush(any(UserEntity.class));
	}

	@Test
	void preventsPublicSignupForAllowlistedAdminEmail() {
		SignupRequest request = new SignupRequest("Admin User", "admin@example.com", "password123");
		when(adminAccess.isAdmin("admin@example.com")).thenReturn(true);

		assertThrows(AdminEmailSignupException.class, () -> authService.register(request));
		org.mockito.Mockito.verify(userRepository, org.mockito.Mockito.never()).saveAndFlush(any(UserEntity.class));
	}
}
