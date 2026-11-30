package com.banking.banking_transaction_system.admin;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import com.banking.banking_transaction_system.user.UserEntity;

@SpringBootTest(properties = "app.admin-emails=ops@example.com")
@AutoConfigureMockMvc
class AdminApiSecurityIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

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
		mockMvc.perform(get("/api/admin/analytics").with(admin)).andExpect(status().isOk());
		mockMvc.perform(get("/api/admin/audit-logs").with(admin)).andExpect(status().isOk());
		mockMvc.perform(get("/api/admin/profile").with(admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.role").value("ADMIN"));
	}
}
