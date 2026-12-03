package com.banking.banking_transaction_system.auth.controller;

import com.banking.banking_transaction_system.admin.service.AdminAccessService;
import com.banking.banking_transaction_system.auth.dto.AuthResponse;
import com.banking.banking_transaction_system.auth.dto.LoginRequest;
import com.banking.banking_transaction_system.auth.dto.SignupRequest;
import com.banking.banking_transaction_system.auth.dto.SignupResponse;
import com.banking.banking_transaction_system.auth.service.AuthService;
import com.banking.banking_transaction_system.user.entity.UserEntity;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthService authService;
	private final AdminAccessService adminAccess;
	private final AuthenticationManager authenticationManager;
	private final SecurityContextRepository securityContextRepository;
	private final SessionAuthenticationStrategy sessionAuthenticationStrategy;

	public AuthController(
			AuthService authService,
			AdminAccessService adminAccess,
			AuthenticationManager authenticationManager,
			SecurityContextRepository securityContextRepository,
			SessionAuthenticationStrategy sessionAuthenticationStrategy) {
		this.authService = authService;
		this.adminAccess = adminAccess;
		this.authenticationManager = authenticationManager;
		this.securityContextRepository = securityContextRepository;
		this.sessionAuthenticationStrategy = sessionAuthenticationStrategy;
	}

	@GetMapping("/csrf")
	public CsrfResponse csrf(CsrfToken csrfToken) {
		return new CsrfResponse(csrfToken.getToken());
	}

	@PostMapping("/signup")
	public ResponseEntity<SignupResponse> signup(
			@Valid @RequestBody SignupRequest request,
			HttpServletRequest httpRequest,
			HttpServletResponse httpResponse) {
		UserEntity user = authService.register(request);
		Authentication authentication = authenticate(user.getEmail(), request.password());
		saveAuthentication(authentication, httpRequest, httpResponse);
		return ResponseEntity.status(HttpStatus.CREATED).body(SignupResponse.from(user));
	}

	@PostMapping("/login")
	public AuthResponse login(
			@Valid @RequestBody LoginRequest request,
			HttpServletRequest httpRequest,
			HttpServletResponse httpResponse) {
		Authentication authentication = authenticate(request.email(), request.password());
		saveAuthentication(authentication, httpRequest, httpResponse);
		UserEntity user = (UserEntity) authentication.getPrincipal();
		return AuthResponse.from(user, adminAccess.isAdmin(user.getEmail()));
	}

	@GetMapping("/me")
	public AuthResponse currentUser(@AuthenticationPrincipal UserEntity user) {
		return AuthResponse.from(user, adminAccess.isAdmin(user.getEmail()));
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout(
			Authentication authentication,
			HttpServletRequest httpRequest,
			HttpServletResponse httpResponse) {
		new SecurityContextLogoutHandler().logout(httpRequest, httpResponse, authentication);
		return ResponseEntity.noContent().build();
	}

	private Authentication authenticate(String email, String password) {
		return authenticationManager.authenticate(
				UsernamePasswordAuthenticationToken.unauthenticated(email, password));
	}

	private void saveAuthentication(
			Authentication authentication,
			HttpServletRequest request,
			HttpServletResponse response) {
		sessionAuthenticationStrategy.onAuthentication(authentication, request, response);
		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(authentication);
		SecurityContextHolder.setContext(context);
		securityContextRepository.saveContext(context, request, response);
	}

	public record CsrfResponse(String token) {
	}
}
