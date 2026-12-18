package com.banking.banking_transaction_system.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.UUID;
import javax.imageio.ImageIO;

import com.banking.banking_transaction_system.account.entity.Account;
import com.banking.banking_transaction_system.account.enums.AccountType;
import com.banking.banking_transaction_system.account.repository.AccountRepository;
import com.banking.banking_transaction_system.account.service.AccountService;
import com.banking.banking_transaction_system.user.entity.UserEntity;
import com.banking.banking_transaction_system.user.profile.repository.UserProfilePhotoRepository;
import com.banking.banking_transaction_system.user.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class AccountApiIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private UserProfilePhotoRepository profilePhotoRepository;

	@Autowired
	private AccountRepository accountRepository;

	@Autowired
	private AccountService accountService;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void postgresUsesIdentityBigintForUserIdsAndBigintForAccountOwnership() {
		String userIdDefinition = jdbcTemplate.queryForObject("""
				SELECT data_type || ':' || is_identity
				FROM information_schema.columns
				WHERE table_schema = current_schema()
					AND table_name = 'app_users'
					AND column_name = 'id'
				""", String.class);
		String accountCustomerIdType = jdbcTemplate.queryForObject("""
				SELECT data_type
				FROM information_schema.columns
				WHERE table_schema = current_schema()
					AND table_name = 'accounts'
					AND column_name = 'customer_id'
				""", String.class);

		assertEquals("bigint:YES", userIdDefinition);
		assertEquals("bigint", accountCustomerIdType);
	}

	@Test
	void signupDoesNotCreateAnAccountAndExistingAccountsRemainOwnerProtected() throws Exception {
		String firstEmail = UUID.randomUUID() + "@example.com";
		String secondEmail = UUID.randomUUID() + "@example.com";
		UserEntity firstCustomer = null;
		UserEntity secondCustomer = null;

		try {
			MockHttpSession firstSession = signup(firstEmail);
			firstCustomer = userRepository.findByEmailIgnoreCase(firstEmail).orElseThrow();
			assertEquals(0, accountRepository.countByCustomer_Id(firstCustomer.getId()));
			Account firstAccount = accountService.createForCustomer(firstCustomer);

			MockHttpSession secondSession = signup(secondEmail);
			secondCustomer = userRepository.findByEmailIgnoreCase(secondEmail).orElseThrow();
			Account secondAccount = accountService.createForCustomer(secondCustomer);

			assertNotEquals(firstAccount.getAccountNumber(), secondAccount.getAccountNumber());

			mockMvc.perform(get("/api/accounts/my-account").session(firstSession))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.accountNumber").value(firstAccount.getAccountNumber()))
					.andExpect(jsonPath("$.balance").value(0.0))
					.andExpect(jsonPath("$.accountType").value("SAVINGS"))
					.andExpect(jsonPath("$.status").value("ACTIVE"));
			mockMvc.perform(get("/api/accounts/balance").session(firstSession))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.accountNumber").value(firstAccount.getAccountNumber()))
					.andExpect(jsonPath("$.balance").value(0.0));
			mockMvc.perform(get("/api/accounts/details").session(firstSession))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.accountNumber").value(firstAccount.getAccountNumber()));
			mockMvc.perform(get("/api/accounts/my-account")
					.session(firstSession)
					.param("customerId", secondCustomer.getId().toString()))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.accountNumber").value(firstAccount.getAccountNumber()));
			mockMvc.perform(get("/api/accounts/my-account"))
					.andExpect(status().isUnauthorized());
		}
		finally {
			deleteCustomerAndAccount(firstCustomer);
			deleteCustomerAndAccount(secondCustomer);
		}
	}

	@Test
	void directAccountCreationRequiresApprovalAndOwnershipStillApplies() throws Exception {
		String firstEmail = UUID.randomUUID() + "@example.com";
		String secondEmail = UUID.randomUUID() + "@example.com";
		UserEntity firstCustomer = null;
		UserEntity secondCustomer = null;

		try {
			MockHttpSession firstSession = signup(firstEmail);
			firstCustomer = userRepository.findByEmailIgnoreCase(firstEmail).orElseThrow();
			MockHttpSession secondSession = signup(secondEmail);
			secondCustomer = userRepository.findByEmailIgnoreCase(secondEmail).orElseThrow();
			accountService.createForCustomer(firstCustomer);
			Account createdAccount = accountService.createForCustomer(firstCustomer, AccountType.CURRENT);
			accountService.createForCustomer(secondCustomer);
			String body = """
					{"accountType":"CURRENT"}
					""";

			mockMvc.perform(post("/api/accounts")
					.session(firstSession)
					.with(csrf())
					.contentType(MediaType.APPLICATION_JSON)
					.content(body))
					.andExpect(status().isGone());
			Long accountId = createdAccount.getId();

			mockMvc.perform(get("/api/accounts/{accountId}", accountId).session(firstSession))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.accountType").value("CURRENT"));
			mockMvc.perform(get("/api/accounts/{accountId}", accountId).session(secondSession))
					.andExpect(status().isNotFound());
			mockMvc.perform(get("/api/accounts").session(firstSession))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.length()").value(2));
		}
		finally {
			deleteCustomerAndAccount(firstCustomer);
			deleteCustomerAndAccount(secondCustomer);
		}
	}

	@Test
	void profilePhotoCanBeReplacedAndIsOnlyAvailableToItsOwner() throws Exception {
		String firstEmail = UUID.randomUUID() + "@example.com";
		String secondEmail = UUID.randomUUID() + "@example.com";
		UserEntity firstCustomer = null;
		UserEntity secondCustomer = null;

		try {
			MockHttpSession firstSession = signup(firstEmail);
			firstCustomer = userRepository.findByEmailIgnoreCase(firstEmail).orElseThrow();
			MockHttpSession secondSession = signup(secondEmail);
			secondCustomer = userRepository.findByEmailIgnoreCase(secondEmail).orElseThrow();

			mockMvc.perform(multipart("/api/profile/photo")
					.file(new MockMultipartFile("file", "portrait.png", "image/png", createImage("png")))
					.session(firstSession)
					.with(csrf()))
					.andExpect(status().isNoContent());
			mockMvc.perform(multipart("/api/profile/photo")
					.file(new MockMultipartFile("file", "portrait.jpg", "image/jpeg", createImage("jpeg")))
					.session(firstSession)
					.with(csrf()))
					.andExpect(status().isNoContent());

			mockMvc.perform(get("/api/profile/photo").session(firstSession))
					.andExpect(status().isOk())
					.andExpect(content().contentType(MediaType.IMAGE_JPEG))
					.andExpect(result -> assertNotEquals(
							0, result.getResponse().getContentAsByteArray().length));
			mockMvc.perform(get("/api/profile/photo").session(secondSession))
					.andExpect(status().isNotFound());
			mockMvc.perform(get("/api/profile/photo"))
					.andExpect(status().isUnauthorized());
			mockMvc.perform(delete("/api/profile/photo").session(firstSession).with(csrf()))
					.andExpect(status().isNoContent());
			mockMvc.perform(get("/api/profile/photo").session(firstSession))
					.andExpect(status().isNotFound());
		}
		finally {
			deleteCustomerAndAccount(firstCustomer);
			deleteCustomerAndAccount(secondCustomer);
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
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.role").value("USER"))
				.andReturn();
		MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
		assertNotNull(session);
		return session;
	}

	private byte[] createImage(String format) throws IOException {
		BufferedImage image = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB);
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		ImageIO.write(image, format, output);
		return output.toByteArray();
	}

	private void deleteCustomerAndAccount(UserEntity customer) {
		if (customer == null) {
			return;
		}
		profilePhotoRepository.deleteById(customer.getId());
		accountRepository.findAllByCustomer_IdOrderByCreatedAtDescIdDesc(customer.getId())
				.forEach(accountRepository::delete);
		userRepository.delete(customer);
	}
}
