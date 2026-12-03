package com.banking.banking_transaction_system.user.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.banking.banking_transaction_system.user.entity.UserEntity;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<UserEntity, Long> {

	Optional<UserEntity> findByEmailIgnoreCase(String email);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select user from UserEntity user where user.id = :userId")
	Optional<UserEntity> findByIdForUpdate(@Param("userId") Long userId);

	boolean existsByEmailIgnoreCase(String email);

	long countByEnabledTrue();

	Page<UserEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);

	@Query("""
			select user from UserEntity user
			where (:search = '' or lower(user.fullName) like lower(concat('%', :search, '%'))
				or lower(user.email) like lower(concat('%', :search, '%'))
				or cast(user.id as string) = :search)
			and (:enabled is null or user.enabled = :enabled)
			order by user.createdAt desc
			""")
	Page<UserEntity> searchAdminUsers(
			@Param("search") String search,
			@Param("enabled") Boolean enabled,
			Pageable pageable);

	@Query(value = """
			SELECT CAST(created_at AS date) AS day, COUNT(*) AS record_count
			FROM app_users
			WHERE created_at >= :since
			GROUP BY CAST(created_at AS date)
			ORDER BY day
			""", nativeQuery = true)
	List<DailyRegistrationProjection> dailyRegistrationsSince(@Param("since") Instant since);

	interface DailyRegistrationProjection {
		java.time.LocalDate getDay();
		long getRecordCount();
	}
}
