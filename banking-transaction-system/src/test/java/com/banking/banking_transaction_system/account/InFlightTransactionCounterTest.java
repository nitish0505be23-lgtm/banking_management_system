package com.banking.banking_transaction_system.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.banking.banking_transaction_system.transaction.service.InFlightTransactionCounter;

import org.junit.jupiter.api.Test;

class InFlightTransactionCounterTest {

	private final InFlightTransactionCounter counter = new InFlightTransactionCounter();

	@Test
	void tracksConcurrentOperationCountAndClearsAfterSuccess() {
		String result = counter.track(() -> {
			assertEquals(1, counter.getCount());
			return "complete";
		});

		assertEquals("complete", result);
		assertEquals(0, counter.getCount());
	}

	@Test
	void clearsCountWhenOperationFails() {
		assertThrows(IllegalStateException.class, () -> counter.track(() -> {
			assertEquals(1, counter.getCount());
			throw new IllegalStateException("failed");
		}));

		assertEquals(0, counter.getCount());
	}
}
