package com.banking.banking_transaction_system.admin.audit.repository;

import com.banking.banking_transaction_system.admin.audit.entity.AdminAuditLog;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AdminAuditLogRepository extends JpaRepository<AdminAuditLog, Long> {

	@Query("""
			select log from AdminAuditLog log
			where (:search = '' or lower(log.actorEmail) like lower(concat('%', :search, '%'))
				or lower(log.action) like lower(concat('%', :search, '%'))
				or lower(log.description) like lower(concat('%', :search, '%')))
			order by log.createdAt desc
			""")
	Page<AdminAuditLog> search(@Param("search") String search, Pageable pageable);
}
