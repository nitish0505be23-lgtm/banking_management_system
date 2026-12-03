package com.banking.banking_transaction_system.logging;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AccountNumberMaskerTest {

	@Test
	void retainsOnlyLastFourCharacters() {
		assertEquals("****7890", AccountNumberMasker.mask("1234567890"));
	}

	@Test
	void fullyMasksAccountNumbersWithFourOrFewerCharacters() {
		assertEquals("****", AccountNumberMasker.mask("1234"));
		assertEquals("***", AccountNumberMasker.mask("123"));
	}

	@Test
	void representsMissingAccountNumbersWithoutExposingAValue() {
		assertEquals("-", AccountNumberMasker.mask(null));
		assertEquals("-", AccountNumberMasker.mask(""));
	}
}
