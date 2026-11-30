package com.banking.banking_transaction_system.auth;

import java.util.Locale;

import com.banking.banking_transaction_system.admin.AdminAccessService;
import com.banking.banking_transaction_system.account.AccountService;
import com.banking.banking_transaction_system.user.UserEntity;
import com.banking.banking_transaction_system.user.UserRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService implements UserDetailsService {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final AccountService accountService;
	private final AdminAccessService adminAccess;

	public AuthService(
			UserRepository userRepository,
			PasswordEncoder passwordEncoder,
			AccountService accountService,
			AdminAccessService adminAccess) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.accountService = accountService;
		this.adminAccess = adminAccess;
	}

	@Transactional
	public UserEntity register(SignupRequest request) {
		String email = normalizeEmail(request.email());
		if (adminAccess.isAdmin(email)) {
			throw new AdminEmailSignupException();
		}
		if (userRepository.existsByEmailIgnoreCase(email)) {
			throw new EmailAlreadyRegisteredException();
		}

		UserEntity user = new UserEntity(
				request.fullName().trim(),
				email,
				passwordEncoder.encode(request.password()));

		UserEntity savedUser;
		try {
			savedUser = userRepository.saveAndFlush(user);
		}
		catch (DataIntegrityViolationException exception) {
			throw new EmailAlreadyRegisteredException();
		}

		accountService.createForCustomer(savedUser);
		return savedUser;
	}

	@Override
	public UserEntity loadUserByUsername(String email) {
		return userRepository.findByEmailIgnoreCase(normalizeEmail(email))
				.orElseThrow(() -> new UsernameNotFoundException("Invalid email or password."));
	}

	private String normalizeEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}
}
