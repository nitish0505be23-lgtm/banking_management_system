package com.banking.banking_transaction_system.account;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountTransactionRepository extends JpaRepository<AccountTransaction, Long> {

	List<AccountTransaction> findByFromAccount_IdOrToAccount_IdOrderByCreatedAtDesc(
			Long fromAccountId,
			Long toAccountId);
}
