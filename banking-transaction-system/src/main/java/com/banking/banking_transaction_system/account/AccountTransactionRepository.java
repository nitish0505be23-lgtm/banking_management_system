package com.banking.banking_transaction_system.account;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface AccountTransactionRepository extends JpaRepository<AccountTransaction, Long> {

	boolean existsByTransactionId(String transactionId);

	List<AccountTransaction> findByTransactionId(String transactionId);

	long countByToAccount_IdIn(Collection<Long> accountIds);

	@Modifying
	@Transactional
	@Query("delete from AccountTransaction transaction "
			+ "where transaction.fromAccount.id in :accountIds "
			+ "or transaction.toAccount.id in :accountIds")
	int deleteAllByAccountIds(@Param("accountIds") Collection<Long> accountIds);

	List<AccountTransaction> findByFromAccount_IdOrToAccount_IdOrderByCreatedAtDesc(
			Long fromAccountId,
			Long toAccountId);
}
