package com.banking.banking_transaction_system.transaction.repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

import com.banking.banking_transaction_system.transaction.entity.AccountTransaction;
import com.banking.banking_transaction_system.transaction.enums.AccountTransactionType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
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

	@Query(value = """
			SELECT CAST(created_at AS date) AS day,
			       COALESCE(SUM(CASE WHEN transaction_type = 'DEPOSIT' THEN amount ELSE 0 END), 0)
			           AS "depositAmount",
			       COALESCE(SUM(CASE WHEN transaction_type = 'WITHDRAWAL' THEN amount ELSE 0 END), 0)
			           AS "withdrawalAmount",
			       COALESCE(SUM(CASE WHEN transaction_type = 'TRANSFER' THEN amount ELSE 0 END), 0)
			           AS "transferAmount"
			FROM account_transactions
			WHERE created_at >= :fromDate AND created_at < :toDate
			GROUP BY CAST(created_at AS date)
			ORDER BY day
			""", nativeQuery = true)
	List<DailyTransactionAmountProjection> dailyAmountsByType(
			@Param("fromDate") LocalDateTime fromDate,
			@Param("toDate") LocalDateTime toDate);

	@Query(value = """
			SELECT account.id AS "accountId",
			       account.account_number AS "accountNumber",
			       customer.full_name AS "holder",
			       COUNT(activity.transaction_id) AS "transactionCount",
			       COALESCE(SUM(activity.amount), 0) AS "transactionVolume"
			FROM (
			    SELECT id AS transaction_id, from_account_id AS account_id, amount
			    FROM account_transactions
			    WHERE from_account_id IS NOT NULL
			    UNION ALL
			    SELECT id AS transaction_id, to_account_id AS account_id, amount
			    FROM account_transactions
			    WHERE to_account_id IS NOT NULL
			) activity
			JOIN accounts account ON account.id = activity.account_id
			JOIN app_users customer ON customer.id = account.customer_id
			GROUP BY account.id, account.account_number, customer.full_name
			HAVING COUNT(activity.transaction_id) > :minimumTransactions
			ORDER BY SUM(activity.amount) DESC, COUNT(activity.transaction_id) DESC, account.id
			""", nativeQuery = true)
	List<AccountTransactionCountProjection> findAccountsWithMoreThanTransactions(
			@Param("minimumTransactions") long minimumTransactions,
			Pageable pageable);

	interface DailyTransactionProjection {
		java.time.LocalDate getDay();
		long getTransactionCount();
		BigDecimal getVolume();
	}

	interface DailyTransactionAmountProjection {
		java.time.LocalDate getDay();
		BigDecimal getDepositAmount();
		BigDecimal getWithdrawalAmount();
		BigDecimal getTransferAmount();
	}

	interface AccountTransactionCountProjection {
		Long getAccountId();
		String getAccountNumber();
		String getHolder();
		long getTransactionCount();
		BigDecimal getTransactionVolume();
	}
}
