package com.banking.banking_transaction_system.logging;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class ApplicationStatusLogger {

	private static final Logger LOGGER = LoggerFactory.getLogger(ApplicationStatusLogger.class);

	@EventListener(ApplicationReadyEvent.class)
	public void logApplicationReady() {
		Map<String, String> previousMdc = MDC.getCopyOfContextMap();
		MDC.put("operation", "application_startup");
		MDC.put("service", "banking-transaction-system");
		try {
			LOGGER.info("event=service_status status=RUNNING health_endpoint=/actuator/health");
		}
		finally {
			if (previousMdc == null) {
				MDC.clear();
			}
			else {
				MDC.setContextMap(previousMdc);
			}
		}
	}
}
