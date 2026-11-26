package com.banking.banking_transaction_system.account;

public class InsufficientFundsException extends RuntimeException {

	public InsufficientFundsException() {
		super("There are not enough funds or money for this transaction.");
	}
}
