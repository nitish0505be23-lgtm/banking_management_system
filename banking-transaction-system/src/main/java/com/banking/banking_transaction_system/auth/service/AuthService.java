package com.banking.banking_transaction_system.auth.service;

import java.util.Locale;

import com.banking.banking_transaction_system.admin.service.AdminAccessService;
import com.banking.banking_transaction_system.auth.dto.SignupRequest;
import com.banking.banking_transaction_system.auth.exception.AdminEmailSignupException;
import com.banking.banking_transaction_system.auth.exception.EmailAlreadyRegisteredException;
import com.banking.banking_transaction_system.user.entity.UserEntity;
import com.banking.banking_transaction_system.user.repository.UserRepository;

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
	private final AdminAccessService adminAccess;

	public AuthService(
			UserRepository userRepository,
			PasswordEncoder passwordEncoder,
			AdminAccessService adminAccess) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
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
