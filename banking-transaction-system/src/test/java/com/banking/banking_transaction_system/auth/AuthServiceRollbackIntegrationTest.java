package com.banking.banking_transaction_system.auth;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

import java.util.UUID;

import com.banking.banking_transaction_system.account.AccountService;
import com.banking.banking_transaction_system.user.UserRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
class AuthServiceRollbackIntegrationTest {

	@Autowired
	private AuthService authService;

	@Autowired
	private UserRepository userRepository;

	@MockitoBean
	private AccountService accountService;

	@Test
	void removesCustomerWhenAccountCreationFails() {
		String email = UUID.randomUUID() + "@example.com";
		doThrow(new IllegalStateException("Account persistence failed"))
				.when(accountService).createForCustomer(any());

		assertThrows(IllegalStateException.class,
				() -> authService.register(new SignupRequest("Customer Name", email, "password123")));

		assertFalse(userRepository.existsByEmailIgnoreCase(email));
	}
}
