package com.banking.banking_transaction_system.transaction.repository;

import java.util.List;

import com.banking.banking_transaction_system.transaction.entity.TransactionAudit;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface TransactionAuditRepository extends JpaRepository<TransactionAudit, Long> {

	List<TransactionAudit> findAllByCustomerId(Long customerId);

	long countByCustomerId(Long customerId);

	@Modifying
	@Transactional
	@Query("delete from TransactionAudit audit where audit.customerId = :customerId")
	int deleteAllByCustomerId(@Param("customerId") Long customerId);
}
