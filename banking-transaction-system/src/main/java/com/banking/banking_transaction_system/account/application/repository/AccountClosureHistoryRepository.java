package com.banking.banking_transaction_system.account.application.repository;

import java.util.List;

import com.banking.banking_transaction_system.account.application.entity.AccountClosureHistory;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountClosureHistoryRepository extends JpaRepository<AccountClosureHistory, Long> {
	List<AccountClosureHistory> findAllByClosureRequest_IdOrderByChangedAtAsc(Long closureRequestId);
}
