package com.banking.banking_transaction_system.auth.exception;

public class AdminEmailSignupException extends RuntimeException {

	public AdminEmailSignupException() {
		super("This email is reserved for an administrator and cannot be registered through public signup.");
	}
}
