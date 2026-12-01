package com.banking.banking_transaction_system.account.application;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountApplicationHistoryRepository extends JpaRepository<AccountApplicationHistory, Long> {
	List<AccountApplicationHistory> findAllByApplication_IdOrderByChangedAtAsc(Long applicationId);
}
