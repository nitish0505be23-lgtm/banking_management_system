package com.banking.banking_transaction_system.account.exception;

public class AccountNotFoundException extends RuntimeException {

	public AccountNotFoundException() {
		super("No account is associated with the authenticated customer.");
	}
}
