package com.banking.banking_transaction_system.account;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface FailedTransactionRepository extends JpaRepository<FailedTransaction, Long> {

	List<FailedTransaction> findAllByCustomerId(Long customerId);

	@Modifying
	@Transactional
	@Query("delete from FailedTransaction failure where failure.customerId = :customerId")
	int deleteAllByCustomerId(@Param("customerId") Long customerId);
}
