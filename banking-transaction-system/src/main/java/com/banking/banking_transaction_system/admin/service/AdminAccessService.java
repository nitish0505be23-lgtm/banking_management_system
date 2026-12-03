package com.banking.banking_transaction_system.admin.service;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class AdminAccessService {

	private final Set<String> adminEmails;

	public AdminAccessService(@Value("${app.admin-emails:}") String configuredEmails) {
		this.adminEmails = Arrays.stream(configuredEmails.split(","))
				.map(String::trim)
				.filter(email -> !email.isEmpty())
				.map(email -> email.toLowerCase(Locale.ROOT))
				.collect(Collectors.toUnmodifiableSet());
	}

	public boolean isAdmin(String email) {
		return email != null && adminEmails.contains(email.trim().toLowerCase(Locale.ROOT));
	}
}
