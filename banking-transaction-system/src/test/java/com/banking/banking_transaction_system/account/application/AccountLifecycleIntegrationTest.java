package com.banking.banking_transaction_system.account.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.banking.banking_transaction_system.account.application.entity.AccountApplication;
import com.banking.banking_transaction_system.account.application.entity.AccountClosureRequest;
import com.banking.banking_transaction_system.account.application.repository.AccountApplicationHistoryRepository;
import com.banking.banking_transaction_system.account.application.repository.AccountApplicationRepository;
import com.banking.banking_transaction_system.account.application.repository.AccountClosureHistoryRepository;
import com.banking.banking_transaction_system.account.application.repository.AccountClosureRequestRepository;
import com.banking.banking_transaction_system.account.entity.Account;
import com.banking.banking_transaction_system.account.repository.AccountRepository;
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

@SpringBootTest(properties = {
		"app.admin-emails=ops@example.com",
		"app.kyc-encryption-key=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY="
})
@AutoConfigureMockMvc
class AccountLifecycleIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private AccountRepository accountRepository;

	@Autowired
	private AccountApplicationRepository applicationRepository;

	@Autowired
	private AccountApplicationHistoryRepository applicationHistoryRepository;

	@Autowired
	private AccountClosureRequestRepository closureRepository;

	@Autowired
	private AccountClosureHistoryRepository closureHistoryRepository;

	@Test
	void applicationApprovalAndZeroBalanceClosureAreOwnedAndAtomic() throws Exception {
		String applicantEmail = UUID.randomUUID() + "@example.com";
		String otherEmail = UUID.randomUUID() + "@example.com";
		UserEntity applicant = null;
		UserEntity other = null;
		try {
			MockHttpSession applicantSession = signup(applicantEmail);
			MockHttpSession otherSession = signup(otherEmail);
			applicant = userRepository.findByEmailIgnoreCase(applicantEmail).orElseThrow();
			other = userRepository.findByEmailIgnoreCase(otherEmail).orElseThrow();
			assertEquals(0, accountRepository.countByCustomer_Id(applicant.getId()));

			String applicationBody = """
					{
						"dateOfBirth":"1990-04-15",
						"phoneNumber":"+919876543210",
						"residentialAddress":"12 Example Street, Bengaluru",
						"panNumber":"ABCDE1234F",
						"aadhaarNumber":"234567890123",
						"accountType":"SAVINGS",
						"occupation":"Engineer",
						"annualIncome":750000
					}
					""";
			MvcResult applicationResult = mockMvc.perform(post("/api/account-applications")
					.session(applicantSession)
					.with(csrf())
					.contentType(MediaType.APPLICATION_JSON)
					.content(applicationBody))
					.andExpect(status().isCreated())
					.andExpect(jsonPath("$.status").value("PENDING"))
					.andExpect(jsonPath("$.fullName").value("Test Customer"))
					.andExpect(jsonPath("$.aadhaarNumberMasked").value("********0123"))
					.andExpect(jsonPath("$.panNumberMasked").value("AB******4F"))
					.andReturn();
			long applicationId = ((Number) com.jayway.jsonpath.JsonPath.read(
					applicationResult.getResponse().getContentAsString(), "$.id")).longValue();

			mockMvc.perform(post("/api/account-applications")
					.session(applicantSession)
					.with(csrf())
					.contentType(MediaType.APPLICATION_JSON)
					.content(applicationBody))
					.andExpect(status().isConflict());
			mockMvc.perform(get("/api/account-applications/{id}", applicationId).session(otherSession))
					.andExpect(status().isNotFound());

			UserEntity admin = new UserEntity("Operations Admin", "ops@example.com", "unused");
			mockMvc.perform(get("/api/admin/account-applications/pending")
					.with(user(admin)))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.totalElements").value(1));
			mockMvc.perform(get("/api/admin/account-applications/{id}", applicationId)
					.with(user(admin)))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.aadhaarNumber").value("234567890123"));
			mockMvc.perform(patch("/api/admin/account-applications/{id}/review", applicationId)
					.with(user(admin)).with(csrf()))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.status").value("UNDER_REVIEW"));
			var approved = mockMvc.perform(patch("/api/admin/account-applications/{id}/approve", applicationId)
					.with(user(admin)).with(csrf()))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.status").value("APPROVED"))
					.andExpect(jsonPath("$.reviewedBy").value("ops@example.com"))
					.andExpect(jsonPath("$.accountNumber").isNotEmpty())
					.andReturn();
			String accountNumber = com.jayway.jsonpath.JsonPath.read(
					approved.getResponse().getContentAsString(), "$.accountNumber");
			Account account = accountRepository.findByAccountNumber(accountNumber).orElseThrow();
			assertEquals(applicant.getId(), account.getCustomer().getId());
			assertEquals(applicationId, account.getApplication().getId());
			assertEquals("0.00", account.getBalance().toPlainString());

			var closureResult = mockMvc.perform(post("/api/accounts/{id}/closure-requests", account.getId())
					.session(applicantSession)
					.with(csrf())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{\"reason\":\"I no longer need this account.\"}"))
					.andExpect(status().isCreated())
					.andExpect(jsonPath("$.status").value("PENDING"))
					.andReturn();
			long closureId = ((Number) com.jayway.jsonpath.JsonPath.read(
					closureResult.getResponse().getContentAsString(), "$.id")).longValue();
			assertEquals("INACTIVE", accountRepository.findById(account.getId()).orElseThrow().getStatus().name());
			mockMvc.perform(patch("/api/admin/closure-requests/{id}/approve", closureId)
					.with(user(admin)).with(csrf()))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.status").value("APPROVED"));
			assertEquals("CLOSED", accountRepository.findById(account.getId()).orElseThrow().getStatus().name());
		} finally {
			cleanup(applicant);
			cleanup(other);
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
		MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
		assertNotNull(session);
		return session;
	}

	private void cleanup(UserEntity user) {
		if (user == null) return;
		for (AccountClosureRequest request : closureRepository
				.findAllByAccount_Customer_IdOrderByRequestedAtDesc(user.getId())) {
			closureHistoryRepository.deleteAll(
					closureHistoryRepository.findAllByClosureRequest_IdOrderByChangedAtAsc(request.getId()));
			closureRepository.delete(request);
		}
		accountRepository.findAllByCustomer_IdOrderByCreatedAtDescIdDesc(user.getId())
				.forEach(accountRepository::delete);
		for (AccountApplication application : applicationRepository
				.findAllByApplicant_IdOrderBySubmittedAtDesc(user.getId())) {
			applicationHistoryRepository.deleteAll(
					applicationHistoryRepository.findAllByApplication_IdOrderByChangedAtAsc(application.getId()));
			applicationRepository.delete(application);
		}
		userRepository.delete(user);
	}
}
