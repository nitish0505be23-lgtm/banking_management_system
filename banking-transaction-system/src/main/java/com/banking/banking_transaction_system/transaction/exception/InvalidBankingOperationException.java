package com.banking.banking_transaction_system.transaction.exception;

public class InvalidBankingOperationException extends RuntimeException {

	public InvalidBankingOperationException(String message) {
		super(message);
	}
}
