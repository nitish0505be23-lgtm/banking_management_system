package com.banking.banking_transaction_system.transaction.service;

import java.math.BigDecimal;

import com.banking.banking_transaction_system.transaction.entity.FailedTransaction;
import com.banking.banking_transaction_system.transaction.enums.AccountTransactionType;
import com.banking.banking_transaction_system.transaction.repository.FailedTransactionRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransactionFailureRecorder {

	private final FailedTransactionRepository failedTransactionRepository;

	public TransactionFailureRecorder(FailedTransactionRepository failedTransactionRepository) {
		this.failedTransactionRepository = failedTransactionRepository;
	}

	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void record(
			Long customerId,
			AccountTransactionType transactionType,
			String transactionId,
			Long fromAccountId,
			Long toAccountId,
			String destinationAccountNumber,
			BigDecimal amount,
			RuntimeException failure) {
		failedTransactionRepository.saveAndFlush(new FailedTransaction(
				customerId,
				transactionType,
				transactionId,
				fromAccountId,
				toAccountId,
				destinationAccountNumber,
				amount,
				failure));
	}
}
