package com.banking.banking_transaction_system.account.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.banking.banking_transaction_system.account.application.entity.AccountApplication;
import com.banking.banking_transaction_system.account.entity.Account;
import com.banking.banking_transaction_system.account.enums.AccountStatus;
import com.banking.banking_transaction_system.account.enums.AccountType;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccountRepository extends JpaRepository<Account, Long> {

	Optional<Account> findByAccountNumber(String accountNumber);

	Optional<Account> findByIdAndCustomer_Id(Long accountId, Long customerId);

	List<Account> findAllByCustomer_IdOrderByCreatedAtDescIdDesc(Long customerId);

	@Query("select account.id from Account account where account.id = :accountId "
			+ "and account.customer.id = :customerId")
	Optional<Long> findIdByIdAndCustomer_Id(
			@Param("accountId") Long accountId,
			@Param("customerId") Long customerId);

	@Query("select account.id from Account account where account.accountNumber = :accountNumber")
	Optional<Long> findIdByAccountNumber(@Param("accountNumber") String accountNumber);

	boolean existsByAccountNumber(String accountNumber);

	long countByCustomer_Id(Long customerId);

	Optional<Account> findByApplication_Id(Long applicationId);

	@EntityGraph(attributePaths = "customer")
	@Query("""
			select account from Account account join account.customer customer
			where (:search = '' or lower(account.accountNumber) like lower(concat('%', :search, '%'))
				or lower(customer.fullName) like lower(concat('%', :search, '%'))
				or cast(account.id as string) = :search)
			and (:status is null or account.status = :status)
			and (:type is null or account.accountType = :type)
			order by account.createdAt desc
			""")
	Page<Account> searchAdminAccounts(
			@Param("search") String search,
			@Param("status") AccountStatus status,
			@Param("type") AccountType type,
			Pageable pageable);

	@Query(value = """
			SELECT CAST(created_at AS date) AS day, COUNT(*) AS record_count
			FROM accounts
			WHERE created_at >= :since
			GROUP BY CAST(created_at AS date)
			ORDER BY day
			""", nativeQuery = true)
	List<DailyAccountProjection> dailyAccountsSince(@Param("since") LocalDateTime since);

	interface DailyAccountProjection {
		java.time.LocalDate getDay();
		long getRecordCount();
	}

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select account from Account account where account.id = :accountId")
	Optional<Account> findByIdForUpdate(@Param("accountId") Long accountId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select account from Account account where account.id = :accountId "
			+ "and account.customer.id = :customerId")
	Optional<Account> findByIdAndCustomer_IdForUpdate(
			@Param("accountId") Long accountId,
			@Param("customerId") Long customerId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select account from Account account where account.id in :accountIds order by account.id")
	List<Account> findAllByIdForUpdate(@Param("accountIds") Collection<Long> accountIds);
}
