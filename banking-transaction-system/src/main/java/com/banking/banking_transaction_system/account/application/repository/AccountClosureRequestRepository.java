package com.banking.banking_transaction_system.account.application.repository;

import java.util.List;
import java.util.Optional;

import com.banking.banking_transaction_system.account.application.entity.AccountClosureRequest;
import com.banking.banking_transaction_system.account.application.enums.AccountClosureStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccountClosureRequestRepository extends JpaRepository<AccountClosureRequest, Long> {

	List<AccountClosureRequest> findAllByAccount_Customer_IdOrderByRequestedAtDesc(Long applicantId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select request from AccountClosureRequest request where request.id = :id")
	Optional<AccountClosureRequest> findByIdForUpdate(@Param("id") Long id);

	@EntityGraph(attributePaths = { "account", "account.customer" })
	@Query("""
			select request from AccountClosureRequest request
			where (:search = '' or lower(request.account.accountNumber) like lower(concat('%', :search, '%'))
				or lower(request.account.customer.fullName) like lower(concat('%', :search, '%'))
				or lower(request.account.customer.email) like lower(concat('%', :search, '%'))
				or cast(request.id as string) = :search)
			and (:status is null or request.status = :status)
			order by request.requestedAt desc
			""")
	Page<AccountClosureRequest> search(
			@Param("search") String search,
			@Param("status") AccountClosureStatus status,
			Pageable pageable);
}
