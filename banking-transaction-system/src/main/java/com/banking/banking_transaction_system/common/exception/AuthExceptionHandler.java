package com.banking.banking_transaction_system.common.exception;

import java.util.Map;

import com.banking.banking_transaction_system.account.exception.AccountNotFoundException;
import com.banking.banking_transaction_system.account.exception.InsufficientFundsException;
import com.banking.banking_transaction_system.auth.exception.AdminEmailSignupException;
import com.banking.banking_transaction_system.auth.exception.EmailAlreadyRegisteredException;
import com.banking.banking_transaction_system.transaction.exception.DuplicateTransactionException;
import com.banking.banking_transaction_system.transaction.exception.InvalidBankingOperationException;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class AuthExceptionHandler {

	@ExceptionHandler(EmailAlreadyRegisteredException.class)
	public ResponseEntity<Map<String, String>> emailAlreadyRegistered(EmailAlreadyRegisteredException exception) {
		return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", exception.getMessage()));
	}

	@ExceptionHandler(AdminEmailSignupException.class)
	public ResponseEntity<Map<String, String>> adminEmailSignup(AdminEmailSignupException exception) {
		return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", exception.getMessage()));
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<Map<String, String>> dataIntegrityConflict(DataIntegrityViolationException exception) {
		return ResponseEntity.status(HttpStatus.CONFLICT)
				.body(Map.of("message", "The request conflicts with existing data."));
	}

	@ExceptionHandler(AccountNotFoundException.class)
	public ResponseEntity<Map<String, String>> accountNotFound(AccountNotFoundException exception) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", exception.getMessage()));
	}

	@ExceptionHandler(InsufficientFundsException.class)
	public ResponseEntity<Map<String, String>> insufficientFunds(InsufficientFundsException exception) {
		return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", exception.getMessage()));
	}

	@ExceptionHandler(DuplicateTransactionException.class)
	public ResponseEntity<Map<String, String>> duplicateTransaction(DuplicateTransactionException exception) {
		return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", exception.getMessage()));
	}

	@ExceptionHandler(InvalidBankingOperationException.class)
	public ResponseEntity<Map<String, String>> invalidBankingOperation(
			InvalidBankingOperationException exception) {
		return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
	}

	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<Map<String, String>> invalidCredentials(AuthenticationException exception) {
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
				.body(Map.of("message", "Invalid email or password."));
	}
}
