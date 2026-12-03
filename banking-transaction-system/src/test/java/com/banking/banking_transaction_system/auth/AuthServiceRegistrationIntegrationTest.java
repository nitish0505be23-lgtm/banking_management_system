package com.banking.banking_transaction_system.auth;

import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.UUID;

import com.banking.banking_transaction_system.account.repository.AccountRepository;
import com.banking.banking_transaction_system.auth.dto.SignupRequest;
import com.banking.banking_transaction_system.auth.service.AuthService;
import com.banking.banking_transaction_system.user.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class AuthServiceRegistrationIntegrationTest {

	@Autowired
	private AuthService authService;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private AccountRepository accountRepository;

	@Test
	void signupLeavesAccountCreationForTheApprovalWorkflow() {
		String email = UUID.randomUUID() + "@example.com";
		var user = authService.register(new SignupRequest("Customer Name", email, "password123"));
		try {
			assertFalse(accountRepository.countByCustomer_Id(user.getId()) > 0);
		} finally {
			userRepository.delete(user);
		}
	}
}
