package com.banking.banking_transaction_system.account.application.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.banking.banking_transaction_system.account.application.entity.AccountApplication;
import com.banking.banking_transaction_system.account.application.enums.AccountApplicationStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccountApplicationRepository extends JpaRepository<AccountApplication, Long> {

	boolean existsByActiveApplicantId(Long applicantId);

	List<AccountApplication> findAllByApplicant_IdOrderBySubmittedAtDesc(Long applicantId);

	Optional<AccountApplication> findByIdAndApplicant_Id(Long id, Long applicantId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select application from AccountApplication application where application.id = :id")
	Optional<AccountApplication> findByIdForUpdate(@Param("id") Long id);

	@Query("""
			select application from AccountApplication application
			where (:search = '' or lower(application.fullName) like lower(concat('%', :search, '%'))
				or lower(application.email) like lower(concat('%', :search, '%'))
				or cast(application.id as string) = :search)
			and (:status is null or application.status = :status)
			and application.submittedAt >= :fromTime
			and application.submittedAt < :toTime
			order by application.submittedAt desc
			""")
	Page<AccountApplication> search(
			@Param("search") String search,
			@Param("status") AccountApplicationStatus status,
			@Param("fromTime") Instant fromTime,
			@Param("toTime") Instant toTime,
			Pageable pageable);
}
