package com.banking.banking_transaction_system.account;

public class DuplicateTransactionException extends RuntimeException {

	public DuplicateTransactionException() {
		super("This transaction ID has already been processed.");
	}
}
