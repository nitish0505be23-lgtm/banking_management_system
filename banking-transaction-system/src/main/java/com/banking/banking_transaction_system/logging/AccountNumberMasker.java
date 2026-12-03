package com.banking.banking_transaction_system.logging;

public final class AccountNumberMasker {

	private AccountNumberMasker() {
	}

	public static String mask(String accountNumber) {
		if (accountNumber == null || accountNumber.isEmpty()) {
			return "-";
		}
		if (accountNumber.length() <= 4) {
			return "*".repeat(accountNumber.length());
		}
		return "****" + accountNumber.substring(accountNumber.length() - 4);
	}
}
