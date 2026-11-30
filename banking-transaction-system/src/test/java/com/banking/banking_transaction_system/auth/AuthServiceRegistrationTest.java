package com.banking.banking_transaction_system.auth;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.banking.banking_transaction_system.account.AccountService;
import com.banking.banking_transaction_system.user.UserEntity;
import com.banking.banking_transaction_system.user.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.banking.banking_transaction_system.admin.AdminAccessService;

class AuthServiceRegistrationTest {

	private UserRepository userRepository;
	private AccountService accountService;
	private PasswordEncoder passwordEncoder;
	private AdminAccessService adminAccess;
	private AuthService authService;

	@BeforeEach
	void setUp() {
		userRepository = mock(UserRepository.class);
		accountService = mock(AccountService.class);
		passwordEncoder = mock(PasswordEncoder.class);
		adminAccess = mock(AdminAccessService.class);
		authService = new AuthService(userRepository, passwordEncoder, accountService, adminAccess);
	}

	@Test
	void createsAccountAfterCustomerIsSaved() {
		SignupRequest request = new SignupRequest("Customer Name", "customer@example.com", "password123");
		when(userRepository.existsByEmailIgnoreCase("customer@example.com")).thenReturn(false);
		when(passwordEncoder.encode("password123")).thenReturn("encoded-password");
		when(userRepository.saveAndFlush(any(UserEntity.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		UserEntity registered = authService.register(request);

		InOrder order = inOrder(userRepository, accountService);
		order.verify(userRepository).saveAndFlush(any(UserEntity.class));
		order.verify(accountService).createForCustomer(registered);
	}

	@Test
	void propagatesAccountCreationFailureSoRegistrationTransactionCanRollBack() {
		SignupRequest request = new SignupRequest("Customer Name", "customer@example.com", "password123");
		when(userRepository.existsByEmailIgnoreCase("customer@example.com")).thenReturn(false);
		when(passwordEncoder.encode("password123")).thenReturn("encoded-password");
		when(userRepository.saveAndFlush(any(UserEntity.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));
		org.mockito.Mockito.doThrow(new IllegalStateException("Account persistence failed"))
				.when(accountService).createForCustomer(any(UserEntity.class));

		assertThrows(IllegalStateException.class, () -> authService.register(request));
	}

	@Test
	void preventsPublicSignupForAllowlistedAdminEmail() {
		SignupRequest request = new SignupRequest("Admin User", "admin@example.com", "password123");
		when(adminAccess.isAdmin("admin@example.com")).thenReturn(true);

		assertThrows(AdminEmailSignupException.class, () -> authService.register(request));
		org.mockito.Mockito.verify(userRepository, org.mockito.Mockito.never()).saveAndFlush(any(UserEntity.class));
	}
}
