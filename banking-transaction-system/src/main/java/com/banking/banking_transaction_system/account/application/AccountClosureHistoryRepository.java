package com.banking.banking_transaction_system.account.application;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountClosureHistoryRepository extends JpaRepository<AccountClosureHistory, Long> {
	List<AccountClosureHistory> findAllByClosureRequest_IdOrderByChangedAtAsc(Long closureRequestId);
}
