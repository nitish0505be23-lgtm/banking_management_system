package com.banking.banking_transaction_system.account;

import java.util.Collection;
import java.util.List;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.banking.banking_transaction_system.account.AccountTransactionType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface AccountTransactionRepository extends JpaRepository<AccountTransaction, Long> {

	boolean existsByTransactionId(String transactionId);

	List<AccountTransaction> findByTransactionId(String transactionId);

	long countByToAccount_IdIn(Collection<Long> accountIds);

	@Modifying
	@Transactional
	@Query("delete from AccountTransaction transaction "
			+ "where transaction.fromAccount.id in :accountIds "
			+ "or transaction.toAccount.id in :accountIds")
	int deleteAllByAccountIds(@Param("accountIds") Collection<Long> accountIds);

	List<AccountTransaction> findByFromAccount_IdOrToAccount_IdOrderByCreatedAtDesc(
			Long fromAccountId,
			Long toAccountId);

	@EntityGraph(attributePaths = { "fromAccount.customer", "toAccount.customer" })
	List<AccountTransaction> findTop8ByOrderByCreatedAtDesc();

	Page<AccountTransaction> findAllByOrderByCreatedAtDesc(Pageable pageable);

	@EntityGraph(attributePaths = { "fromAccount.customer", "toAccount.customer" })
	@Query("""
			select transaction from AccountTransaction transaction
			left join transaction.fromAccount fromAccount
			left join fromAccount.customer fromCustomer
			left join transaction.toAccount toAccount
			left join toAccount.customer toCustomer
			where (:search = '' or lower(transaction.transactionId) like lower(concat('%', :search, '%'))
				or lower(fromAccount.accountNumber) like lower(concat('%', :search, '%'))
				or lower(toAccount.accountNumber) like lower(concat('%', :search, '%'))
				or lower(fromCustomer.fullName) like lower(concat('%', :search, '%'))
				or lower(toCustomer.fullName) like lower(concat('%', :search, '%')))
			and (:type is null or transaction.type = :type)
			and transaction.createdAt >= :fromDate
			and transaction.createdAt < :toDate
			order by transaction.createdAt desc
			""")
	Page<AccountTransaction> searchAdminTransactions(
			@Param("search") String search,
			@Param("type") AccountTransactionType type,
			@Param("fromDate") LocalDateTime fromDate,
			@Param("toDate") LocalDateTime toDate,
			Pageable pageable);

	long countByCreatedAtBetween(LocalDateTime start, LocalDateTime end);

	@Query("select coalesce(sum(transaction.amount), 0) from AccountTransaction transaction")
	BigDecimal sumAllAmounts();

	@Query(value = """
			SELECT CAST(created_at AS date) AS day,
			       COUNT(*) AS transaction_count,
			       COALESCE(SUM(amount), 0) AS volume
			FROM account_transactions
			WHERE created_at >= :since
			GROUP BY CAST(created_at AS date)
			ORDER BY day
			""", nativeQuery = true)
	List<DailyTransactionProjection> dailyActivitySince(@Param("since") LocalDateTime since);

	interface DailyTransactionProjection {
		java.time.LocalDate getDay();
		long getTransactionCount();
		BigDecimal getVolume();
	}
}
