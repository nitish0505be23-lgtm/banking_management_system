package com.banking.banking_transaction_system.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import com.banking.banking_transaction_system.account.entity.Account;
import com.banking.banking_transaction_system.account.service.AccountService;
import com.banking.banking_transaction_system.admin.service.AdminManagementService;
import com.banking.banking_transaction_system.transaction.entity.AccountTransaction;
import com.banking.banking_transaction_system.transaction.entity.FailedTransaction;
import com.banking.banking_transaction_system.transaction.enums.AccountTransactionType;
import com.banking.banking_transaction_system.transaction.exception.InvalidBankingOperationException;
import com.banking.banking_transaction_system.transaction.repository.AccountTransactionRepository;
import com.banking.banking_transaction_system.transaction.repository.FailedTransactionRepository;
import com.banking.banking_transaction_system.user.entity.UserEntity;
import com.banking.banking_transaction_system.user.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "app.admin-emails=ops@example.com")
@AutoConfigureMockMvc
class AdminApiSecurityIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private AdminManagementService managementService;

	@Autowired
	private AccountService accountService;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private AccountTransactionRepository transactionRepository;

	@Autowired
	private FailedTransactionRepository failedTransactionRepository;

	@Test
	void regularAuthenticatedUserCannotReadAdminDashboard() throws Exception {
		mockMvc.perform(get("/api/admin/dashboard").with(user("customer@example.com").roles("USER")))
				.andExpect(status().isForbidden());
	}

	@Test
	void allowlistedUserCanReadLiveDashboard() throws Exception {
		mockMvc.perform(get("/api/admin/dashboard").with(user("ops@example.com").roles("USER")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalUsers").isNumber())
				.andExpect(jsonPath("$.activeUsers").isNumber())
				.andExpect(jsonPath("$.pendingTransactions").isNumber())
				.andExpect(jsonPath("$.transactionOverview").isArray());
		mockMvc.perform(get("/api/admin/transactions/in-flight").with(user("ops@example.com").roles("USER")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$").isNumber());
	}

	@Test
	void adminCanLoadAllManagementViews() throws Exception {
		var admin = user(new UserEntity("Operations Admin", "ops@example.com", "unused"));
		mockMvc.perform(get("/api/admin/users").with(admin)).andExpect(status().isOk());
		mockMvc.perform(get("/api/admin/accounts").with(admin)).andExpect(status().isOk());
		mockMvc.perform(get("/api/admin/transactions").with(admin)).andExpect(status().isOk());
		mockMvc.perform(get("/api/admin/analytics").with(admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.topAccounts").isArray())
				.andExpect(jsonPath("$.failuresByReason").isArray())
				.andExpect(jsonPath("$.dailyAmountsByType").isArray())
				.andExpect(jsonPath("$.accountsOverThreshold").isArray());
		mockMvc.perform(get("/api/admin/analytics")
						.param("minimumTransactions", "-1")
						.with(admin))
				.andExpect(status().isBadRequest());
		mockMvc.perform(get("/api/admin/audit-logs").with(admin)).andExpect(status().isOk());
		mockMvc.perform(get("/api/admin/profile").with(admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.role").value("ADMIN"));
	}

	@Test
	@Transactional
	void analyticsReportsCountBothSidesOfTransfersAndIncludeCustomerFailures() {
		UserEntity customer = userRepository.saveAndFlush(new UserEntity(
				"Analytics Customer", UUID.randomUUID() + "@example.com", "unused"));
		Account firstAccount = accountService.createForCustomer(customer);
		Account secondAccount = accountService.createForCustomer(customer);
		transactionRepository.saveAndFlush(new AccountTransaction(
				AccountTransactionType.DEPOSIT, null, firstAccount, new BigDecimal("500.00"), UUID.randomUUID().toString()));
		transactionRepository.saveAndFlush(new AccountTransaction(
				AccountTransactionType.WITHDRAWAL, firstAccount, null, new BigDecimal("300.00"), UUID.randomUUID().toString()));
		transactionRepository.saveAndFlush(new AccountTransaction(
				AccountTransactionType.TRANSFER,
				firstAccount,
				secondAccount,
				new BigDecimal("100.00"),
				UUID.randomUUID().toString()));
		String failureReason = "analytics-test-" + UUID.randomUUID();
		failedTransactionRepository.saveAndFlush(new FailedTransaction(
				customer.getId(),
				AccountTransactionType.WITHDRAWAL,
				UUID.randomUUID().toString(),
				firstAccount.getId(),
				null,
				null,
				new BigDecimal("50.00"),
				new InvalidBankingOperationException(failureReason)));

		var reports = managementService.analytics(30, 1);
		var firstAccountMetric = reports.accountsOverThreshold().stream()
				.filter(metric -> metric.accountId().equals(firstAccount.getId()))
				.findFirst()
				.orElseThrow();
		assertEquals(3, firstAccountMetric.transactionCount());
		assertEquals(new BigDecimal("900.00"), firstAccountMetric.transactionVolume());
		assertTrue(reports.accountsOverThreshold().stream()
				.noneMatch(metric -> metric.accountId().equals(secondAccount.getId())));
		assertTrue(reports.topAccounts().size() <= 10);
		assertTrue(reports.failuresByReason().stream()
				.anyMatch(metric -> metric.description().equals(failureReason) && metric.transactionCount() == 1));

		var todayAmounts = reports.dailyAmountsByType().stream()
				.filter(metric -> metric.date().equals(LocalDate.now()))
				.findFirst()
				.orElseThrow();
		assertTrue(todayAmounts.depositAmount().compareTo(new BigDecimal("500.00")) >= 0);
		assertTrue(todayAmounts.withdrawalAmount().compareTo(new BigDecimal("300.00")) >= 0);
		assertTrue(todayAmounts.transferAmount().compareTo(new BigDecimal("100.00")) >= 0);

		var customerHistory = managementService.userDetail(customer.getId());
		assertEquals(4, customerHistory.transactions().size());
		assertTrue(customerHistory.transactions().stream().anyMatch(transaction ->
				"FAILED".equals(transaction.status())
						&& failureReason.equals(transaction.reason())
						&& firstAccount.getAccountNumber().equals(transaction.senderAccount())));
	}
}
