package com.banking.banking_transaction_system.admin;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.banking.banking_transaction_system.admin.service.AdminAccessService;

import org.junit.jupiter.api.Test;

class AdminAccessServiceTest {

	@Test
	void matchesConfiguredAdminEmailsCaseInsensitivelyAndIgnoresWhitespace() {
		AdminAccessService access = new AdminAccessService(" admin@example.com, OPS@example.com ");

		assertTrue(access.isAdmin("ADMIN@example.com"));
		assertTrue(access.isAdmin("ops@example.com"));
		assertFalse(access.isAdmin("customer@example.com"));
		assertFalse(access.isAdmin(null));
	}

	@Test
	void deniesAdminAccessWhenAllowlistIsEmpty() {
		AdminAccessService access = new AdminAccessService("");

		assertFalse(access.isAdmin("admin@example.com"));
	}
}
