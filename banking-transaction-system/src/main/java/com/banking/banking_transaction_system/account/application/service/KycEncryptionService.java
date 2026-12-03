package com.banking.banking_transaction_system.account.application.service;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class KycEncryptionService {

	private static final int NONCE_LENGTH = 12;
	private static final int TAG_LENGTH_BITS = 128;
	private final SecureRandom secureRandom = new SecureRandom();
	private final String encodedKey;

	public KycEncryptionService(@Value("${app.kyc-encryption-key:}") String encodedKey) {
		this.encodedKey = encodedKey;
	}

	public String encrypt(String value) {
		try {
			byte[] nonce = new byte[NONCE_LENGTH];
			secureRandom.nextBytes(nonce);
			Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
			cipher.init(Cipher.ENCRYPT_MODE, key(), new GCMParameterSpec(TAG_LENGTH_BITS, nonce));
			byte[] ciphertext = cipher.doFinal(value.getBytes(StandardCharsets.UTF_8));
			return Base64.getEncoder().encodeToString(ByteBuffer.allocate(nonce.length + ciphertext.length)
					.put(nonce)
					.put(ciphertext)
					.array());
		} catch (GeneralSecurityException exception) {
			throw new IllegalStateException("Could not encrypt KYC data.", exception);
		}
	}

	public String decrypt(String encryptedValue) {
		try {
			byte[] encrypted = Base64.getDecoder().decode(encryptedValue);
			if (encrypted.length <= NONCE_LENGTH) {
				throw new IllegalArgumentException("Invalid encrypted KYC value.");
			}
			ByteBuffer buffer = ByteBuffer.wrap(encrypted);
			byte[] nonce = new byte[NONCE_LENGTH];
			buffer.get(nonce);
			byte[] ciphertext = new byte[buffer.remaining()];
			buffer.get(ciphertext);
			Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
			cipher.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(TAG_LENGTH_BITS, nonce));
			return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
		} catch (GeneralSecurityException | IllegalArgumentException exception) {
			throw new IllegalStateException("Could not decrypt stored KYC data; verify the configured encryption key.",
					exception);
		}
	}

	private SecretKeySpec key() {
		if (encodedKey == null || encodedKey.isBlank()) {
			throw new ResponseStatusException(
					HttpStatus.SERVICE_UNAVAILABLE, "KYC_ENCRYPTION_KEY is required to process account applications.");
		}
		try {
			byte[] key = Base64.getDecoder().decode(encodedKey);
			if (key.length != 32) {
				throw new IllegalArgumentException("KYC key must be 32 bytes.");
			}
			return new SecretKeySpec(key, "AES");
		} catch (IllegalArgumentException exception) {
			throw new ResponseStatusException(
					HttpStatus.SERVICE_UNAVAILABLE, "KYC_ENCRYPTION_KEY must be a Base64-encoded 32-byte key.");
		}
	}
}
