package com.banking.banking_transaction_system.transaction.service;

import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

import org.springframework.stereotype.Component;

@Component
public class InFlightTransactionCounter {

	private final AtomicLong count = new AtomicLong();

	public long getCount() {
		return count.get();
	}

	public <T> T track(Supplier<T> operation) {
		count.incrementAndGet();
		try {
			return operation.get();
		}
		finally {
			count.decrementAndGet();
		}
	}
}
