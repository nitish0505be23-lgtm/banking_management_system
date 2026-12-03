package com.banking.banking_transaction_system.account.application.repository;

import java.util.List;

import com.banking.banking_transaction_system.account.application.entity.AccountApplicationHistory;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountApplicationHistoryRepository extends JpaRepository<AccountApplicationHistory, Long> {
	List<AccountApplicationHistory> findAllByApplication_IdOrderByChangedAtAsc(Long applicationId);
}
