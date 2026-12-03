package com.banking.banking_transaction_system.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.banking.banking_transaction_system.account.entity.Account;
import com.banking.banking_transaction_system.account.repository.AccountRepository;
import com.banking.banking_transaction_system.account.service.AccountService;
import com.banking.banking_transaction_system.transaction.entity.AccountTransaction;
import com.banking.banking_transaction_system.transaction.entity.TransactionAudit;
import com.banking.banking_transaction_system.transaction.enums.AccountTransactionType;
import com.banking.banking_transaction_system.transaction.repository.AccountTransactionRepository;
import com.banking.banking_transaction_system.transaction.repository.FailedTransactionRepository;
import com.banking.banking_transaction_system.transaction.repository.TransactionAuditRepository;
import com.banking.banking_transaction_system.user.entity.UserEntity;
import com.banking.banking_transaction_system.user.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class BankingOperationsIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private AccountRepository accountRepository;

	@Autowired
	private AccountService accountService;

	@Autowired
	private AccountTransactionRepository transactionRepository;

	@Autowired
	private TransactionAuditRepository auditRepository;

	@Autowired
	private FailedTransactionRepository failedTransactionRepository;

	@Test
	void demoFundingInternalTransferAndHistoryWorkWithoutAllowingOverspending() throws Exception {
		String senderEmail = UUID.randomUUID() + "@example.com";
		String recipientEmail = UUID.randomUUID() + "@example.com";
		UserEntity sender = null;
		UserEntity recipient = null;

		try {
			MockHttpSession senderSession = signup(senderEmail);
			MockHttpSession recipientSession = signup(recipientEmail);
			sender = userRepository.findByEmailIgnoreCase(senderEmail).orElseThrow();
			recipient = userRepository.findByEmailIgnoreCase(recipientEmail).orElseThrow();
			Account senderAccount = accountRepository
					.findAllByCustomer_IdOrderByCreatedAtDescIdDesc(sender.getId()).get(0);
			Account recipientAccount = accountRepository
					.findAllByCustomer_IdOrderByCreatedAtDescIdDesc(recipient.getId()).get(0);

			mockMvc.perform(post("/api/accounts/{accountId}/deposit", senderAccount.getId())
					.session(senderSession)
					.with(csrf())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{\"amount\":500.00}"))
					.andExpect(status().isCreated())
					.andExpect(jsonPath("$.type").value("DEPOSIT"))
					.andExpect(jsonPath("$.direction").value("CREDIT"));

			mockMvc.perform(post("/api/transfers")
					.session(senderSession)
					.with(csrf())
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{"sourceAccountId":%d,"destinationAccountNumber":"%s","amount":125.00}
							""".formatted(senderAccount.getId(), recipientAccount.getAccountNumber())))
					.andExpect(status().isCreated())
					.andExpect(jsonPath("$.type").value("TRANSFER"))
					.andExpect(jsonPath("$.direction").value("DEBIT"))
					.andExpect(jsonPath("$.counterpartyAccountNumber").value(recipientAccount.getAccountNumber()));

			mockMvc.perform(post("/api/accounts/{accountId}/withdraw", senderAccount.getId())
					.session(senderSession)
					.with(csrf())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{\"amount\":25.00}"))
					.andExpect(status().isCreated())
					.andExpect(jsonPath("$.type").value("WITHDRAWAL"));

			mockMvc.perform(get("/api/accounts/{accountId}", senderAccount.getId()).session(senderSession))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.balance").value(350.0));
			assertEquals(3, auditRepository.findAllByCustomerId(sender.getId()).size());
			mockMvc.perform(get("/api/accounts/{accountId}", recipientAccount.getId()).session(recipientSession))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.balance").value(125.0));
			TransactionAudit transferAudit = auditRepository.findAllByCustomerId(sender.getId()).stream()
					.filter(audit -> audit.getTransactionType() == AccountTransactionType.TRANSFER)
					.findFirst()
					.orElseThrow();
			assertEquals(senderAccount.getId(), transferAudit.getFromAccountId());
			assertEquals(recipientAccount.getId(), transferAudit.getToAccountId());
			mockMvc.perform(get("/api/accounts/{accountId}/transactions", senderAccount.getId())
					.session(senderSession))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.length()").value(3));
			mockMvc.perform(get("/api/accounts/{accountId}/transactions", recipientAccount.getId())
					.session(recipientSession))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.length()").value(1))
					.andExpect(jsonPath("$[0].direction").value("CREDIT"));

			mockMvc.perform(post("/api/transfers")
					.session(senderSession)
					.with(csrf())
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{"sourceAccountId":%d,"destinationAccountNumber":"%s","amount":9999.00}
							""".formatted(senderAccount.getId(), recipientAccount.getAccountNumber())))
					.andExpect(status().isConflict());
			mockMvc.perform(get("/api/accounts/{accountId}", senderAccount.getId()).session(senderSession))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.balance").value(350.0));
			assertEquals(1, failedTransactionRepository.findAllByCustomerId(sender.getId()).size());

			mockMvc.perform(post("/api/accounts/{accountId}/withdraw", senderAccount.getId())
					.session(recipientSession)
					.with(csrf())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{\"amount\":1.00}"))
					.andExpect(status().isNotFound());
			assertEquals(1, failedTransactionRepository.findAllByCustomerId(recipient.getId()).size());
		}
		finally {
			deleteCustomerAndAccounts(sender);
			deleteCustomerAndAccounts(recipient);
		}
	}

	private MockHttpSession signup(String email) throws Exception {
		String request = """
				{"fullName":"Test Customer","email":"%s","password":"test-password-123"}
				""".formatted(email);
		MvcResult result = mockMvc.perform(post("/api/auth/signup")
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content(request))
				.andExpect(status().isCreated())
				.andReturn();
		UserEntity customer = userRepository.findByEmailIgnoreCase(email).orElseThrow();
		accountService.createForCustomer(customer);
		MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
		assertNotNull(session);
		return session;
	}

	private void deleteCustomerAndAccounts(UserEntity customer) {
		if (customer == null) {
			return;
		}
		auditRepository.deleteAll(auditRepository.findAllByCustomerId(customer.getId()));
		failedTransactionRepository.deleteAll(failedTransactionRepository.findAllByCustomerId(customer.getId()));
		List<Account> accounts = accountRepository
				.findAllByCustomer_IdOrderByCreatedAtDescIdDesc(customer.getId());
		Set<Long> transactionIds = new HashSet<>();
		for (Account account : accounts) {
			transactionRepository
					.findByFromAccount_IdOrToAccount_IdOrderByCreatedAtDesc(account.getId(), account.getId())
					.stream()
					.map(AccountTransaction::getId)
					.forEach(transactionIds::add);
		}
		transactionRepository.deleteAllById(transactionIds);
		accountRepository.deleteAll(accounts);
		userRepository.delete(customer);
	}
}
