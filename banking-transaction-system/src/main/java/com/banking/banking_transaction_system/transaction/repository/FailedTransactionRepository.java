package com.banking.banking_transaction_system.transaction.repository;

import java.time.LocalDateTime;
import java.util.List;

import com.banking.banking_transaction_system.transaction.entity.FailedTransaction;
import com.banking.banking_transaction_system.transaction.enums.AccountTransactionType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface FailedTransactionRepository extends JpaRepository<FailedTransaction, Long> {

	List<FailedTransaction> findAllByCustomerId(Long customerId);

	long count();

	Page<FailedTransaction> findAllByOrderByAttemptedAtDesc(Pageable pageable);

	@Query("""
			select failure.exceptionType as reason,
			       failure.failureReason as description,
			       count(failure) as transactionCount
			from FailedTransaction failure
			group by failure.exceptionType, failure.failureReason
			order by count(failure) desc, failure.exceptionType
			""")
	List<FailureReasonProjection> countFailuresByReason();

	@Query("""
			select failure from FailedTransaction failure
			where (:search = '' or lower(coalesce(failure.transactionId, '')) like lower(concat('%', :search, '%'))
				or lower(failure.failureReason) like lower(concat('%', :search, '%'))
				or lower(failure.exceptionType) like lower(concat('%', :search, '%'))
				or lower(coalesce(failure.destinationAccountNumber, '')) like lower(concat('%', :search, '%')))
			and (:type is null or failure.transactionType = :type)
			and failure.attemptedAt >= :fromDate
			and failure.attemptedAt < :toDate
			order by failure.attemptedAt desc
			""")
	Page<FailedTransaction> searchAdminFailures(
			@Param("search") String search,
			@Param("type") AccountTransactionType type,
			@Param("fromDate") LocalDateTime fromDate,
			@Param("toDate") LocalDateTime toDate,
			Pageable pageable);

	@Modifying
	@Transactional
	@Query("delete from FailedTransaction failure where failure.customerId = :customerId")
	int deleteAllByCustomerId(@Param("customerId") Long customerId);

	interface FailureReasonProjection {
		String getReason();
		String getDescription();
		long getTransactionCount();
	}
}
