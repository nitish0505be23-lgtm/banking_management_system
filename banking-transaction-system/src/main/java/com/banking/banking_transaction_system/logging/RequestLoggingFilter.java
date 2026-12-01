package com.banking.banking_transaction_system.logging;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class RequestLoggingFilter extends OncePerRequestFilter {

	private static final Logger LOGGER = LoggerFactory.getLogger(RequestLoggingFilter.class);
	private static final String REQUEST_ID_HEADER = "X-Request-ID";

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		Map<String, String> previousMdc = MDC.getCopyOfContextMap();
		String requestId = requestId(request.getHeader(REQUEST_ID_HEADER));
		MDC.put("transactionId", "-");
		MDC.put("requestId", requestId);
		MDC.put("accountNumber", "-");
		MDC.put("operation", request.getMethod() + " " + request.getRequestURI());
		MDC.put("service", "banking-transaction-system");
		response.setHeader(REQUEST_ID_HEADER, requestId);

		LOGGER.info("event=request_started");
		try {
			filterChain.doFilter(request, response);
		}
		catch (IOException | ServletException | RuntimeException exception) {
			LOGGER.error("event=request_failed errorType={}", exception.getClass().getSimpleName(), exception);
			throw exception;
		}
		finally {
			LOGGER.info("event=request_completed status={}", response.getStatus());
			if (previousMdc == null) {
				MDC.clear();
			}
			else {
				MDC.setContextMap(previousMdc);
			}
		}
	}

	private String requestId(String candidate) {
		if (candidate != null && candidate.matches("[A-Za-z0-9._-]{1,64}")) {
			return candidate;
		}
		return UUID.randomUUID().toString();
	}
}
