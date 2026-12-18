package com.banking.banking_transaction_system.user.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Instant;
import java.util.Optional;
import javax.imageio.ImageIO;

import com.banking.banking_transaction_system.user.entity.UserEntity;
import com.banking.banking_transaction_system.user.profile.entity.UserProfilePhoto;
import com.banking.banking_transaction_system.user.profile.repository.UserProfilePhotoRepository;
import com.banking.banking_transaction_system.user.profile.service.UserProfilePhotoService;
import com.banking.banking_transaction_system.user.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

class UserProfilePhotoServiceTest {

	private UserProfilePhotoRepository photoRepository;
	private UserRepository userRepository;
	private UserProfilePhotoService photoService;

	@BeforeEach
	void setUp() {
		photoRepository = mock(UserProfilePhotoRepository.class);
		userRepository = mock(UserRepository.class);
		photoService = new UserProfilePhotoService(photoRepository, userRepository);
		when(photoRepository.saveAndFlush(any(UserProfilePhoto.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));
	}

	@Test
	void acceptsAndNormalizesPngImage() throws Exception {
		UserEntity user = mock(UserEntity.class);
		when(user.getId()).thenReturn(7L);
		when(userRepository.getReferenceById(7L)).thenReturn(user);
		when(photoRepository.findById(7L)).thenReturn(Optional.empty());
		MockMultipartFile upload = new MockMultipartFile(
				"file", "portrait.png", "application/octet-stream", createImage("png"));

		photoService.saveForUser(user, upload);

		var savedPhoto = org.mockito.ArgumentCaptor.forClass(UserProfilePhoto.class);
		verify(photoRepository).saveAndFlush(savedPhoto.capture());
		assertEquals("image/png", savedPhoto.getValue().getContentType());
		BufferedImage normalized = ImageIO.read(new ByteArrayInputStream(savedPhoto.getValue().getImageData()));
		assertNotNull(normalized);
		assertEquals(4, normalized.getWidth());
		assertEquals(4, normalized.getHeight());
	}

	@Test
	void replacesAnExistingPhotoForTheSameUser() throws Exception {
		UserEntity user = mock(UserEntity.class);
		when(user.getId()).thenReturn(7L);
		UserProfilePhoto existingPhoto = new UserProfilePhoto(user, "image/png", createImage("png"), Instant.now());
		when(photoRepository.findById(7L)).thenReturn(Optional.of(existingPhoto));
		MockMultipartFile upload = new MockMultipartFile(
				"file", "replacement.png", "image/png", createImage("png", 8));

		photoService.saveForUser(user, upload);

		verify(photoRepository).saveAndFlush(existingPhoto);
		BufferedImage normalized = ImageIO.read(new ByteArrayInputStream(existingPhoto.getImageData()));
		assertEquals(8, normalized.getWidth());
	}

	@Test
	void rejectsUnsupportedImageTypes() {
		MockMultipartFile upload = new MockMultipartFile(
				"file", "portrait.svg", "image/svg+xml", "<svg></svg>".getBytes(java.nio.charset.StandardCharsets.UTF_8));

		ResponseStatusException exception = assertThrows(
				ResponseStatusException.class,
				() -> photoService.saveForUser(mock(UserEntity.class), upload));

		assertEquals(HttpStatus.UNSUPPORTED_MEDIA_TYPE, exception.getStatusCode());
	}

	@Test
	void rejectsOversizedImagesBeforeDecoding() {
		byte[] oversized = new byte[(int) UserProfilePhotoService.MAX_IMAGE_BYTES + 1];
		MockMultipartFile upload = new MockMultipartFile(
				"file", "portrait.png", "image/png", oversized);

		ResponseStatusException exception = assertThrows(
				ResponseStatusException.class,
				() -> photoService.saveForUser(mock(UserEntity.class), upload));

		assertEquals(HttpStatus.PAYLOAD_TOO_LARGE, exception.getStatusCode());
	}

	private byte[] createImage(String format) throws IOException {
		return createImage(format, 4);
	}

	private byte[] createImage(String format, int size) throws IOException {
		BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		ImageIO.write(image, format, output);
		return output.toByteArray();
	}
}
