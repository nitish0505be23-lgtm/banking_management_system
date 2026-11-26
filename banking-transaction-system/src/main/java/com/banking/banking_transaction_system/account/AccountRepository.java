package com.banking.banking_transaction_system.account;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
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
