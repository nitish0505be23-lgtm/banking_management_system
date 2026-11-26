package com.banking.banking_transaction_system.account;

public class InvalidBankingOperationException extends RuntimeException {

	public InvalidBankingOperationException(String message) {
		super(message);
	}
}
