package com.banking.banking_transaction_system.account.exception;

public class InsufficientFundsException extends RuntimeException {

	public InsufficientFundsException() {
		super("There are not enough  Money for this transaction.");
	}
}
