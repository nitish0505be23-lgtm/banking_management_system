package com.banking.banking_transaction_system.user.profile.service;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.Iterator;
import java.util.Optional;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import com.banking.banking_transaction_system.user.entity.UserEntity;
import com.banking.banking_transaction_system.user.profile.entity.UserProfilePhoto;
import com.banking.banking_transaction_system.user.profile.repository.UserProfilePhotoRepository;
import com.banking.banking_transaction_system.user.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserProfilePhotoService {

	public static final long MAX_IMAGE_BYTES = 2L * 1024 * 1024;
	private static final int MAX_IMAGE_DIMENSION = 2048;
	private static final long MAX_IMAGE_PIXELS = 4_194_304L;

	private final UserProfilePhotoRepository photoRepository;
	private final UserRepository userRepository;

	public UserProfilePhotoService(UserProfilePhotoRepository photoRepository, UserRepository userRepository) {
		this.photoRepository = photoRepository;
		this.userRepository = userRepository;
	}

	@Transactional(readOnly = true)
	public UserProfilePhoto getForUser(Long userId) {
		return photoRepository.findById(userId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No profile photo has been uploaded."));
	}

	@Transactional
	public void saveForUser(UserEntity user, MultipartFile upload) {
		if (upload == null || upload.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a JPG or PNG image to upload.");
		}
		if (upload.getSize() > MAX_IMAGE_BYTES) {
			throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Profile photos must be 2 MB or smaller.");
		}

		ProcessedImage processedImage = processImage(upload);
		Instant updatedAt = Instant.now();
		Optional<UserProfilePhoto> existingPhoto = photoRepository.findById(user.getId());
		UserProfilePhoto photo;
		if (existingPhoto.isPresent()) {
			photo = existingPhoto.get();
			photo.replace(processedImage.contentType(), processedImage.data(), updatedAt);
		}
		else {
			photo = new UserProfilePhoto(
					userRepository.getReferenceById(user.getId()),
					processedImage.contentType(),
					processedImage.data(),
					updatedAt);
		}
		photoRepository.saveAndFlush(photo);
	}

	@Transactional
	public void deleteForUser(Long userId) {
		photoRepository.deleteById(userId);
	}

	private ProcessedImage processImage(MultipartFile upload) {
		try (InputStream uploadStream = upload.getInputStream();
				ImageInputStream imageInput = ImageIO.createImageInputStream(uploadStream)) {
			if (imageInput == null) {
				throw invalidImage();
			}

			Iterator<ImageReader> readers = ImageIO.getImageReaders(imageInput);
			if (!readers.hasNext()) {
				throw unsupportedImage();
			}

			ImageReader reader = readers.next();
			try {
				reader.setInput(imageInput, true, true);
				String format = reader.getFormatName().toLowerCase(java.util.Locale.ROOT);
				String outputFormat;
				String contentType;
				if ("png".equals(format)) {
					outputFormat = "png";
					contentType = "image/png";
				}
				else if ("jpeg".equals(format) || "jpg".equals(format)) {
					outputFormat = "jpeg";
					contentType = "image/jpeg";
				}
				else {
					throw unsupportedImage();
				}

				int width = reader.getWidth(0);
				int height = reader.getHeight(0);
				if (width <= 0 || height <= 0
						|| width > MAX_IMAGE_DIMENSION || height > MAX_IMAGE_DIMENSION
						|| (long) width * height > MAX_IMAGE_PIXELS) {
					throw new ResponseStatusException(
							HttpStatus.PAYLOAD_TOO_LARGE, "Profile photos must be no larger than 2048 by 2048 pixels.");
				}

				BufferedImage image = reader.read(0);
				if (image == null) {
					throw invalidImage();
				}

				ByteArrayOutputStream normalizedImage = new ByteArrayOutputStream();
				if (!ImageIO.write(image, outputFormat, normalizedImage)) {
					throw new IllegalStateException("No image encoder is available for profile photos.");
				}
				byte[] data = normalizedImage.toByteArray();
				if (data.length > MAX_IMAGE_BYTES) {
					throw new ResponseStatusException(
							HttpStatus.PAYLOAD_TOO_LARGE, "Processed profile photos must be 2 MB or smaller.");
				}
				return new ProcessedImage(contentType, data);
			}
			finally {
				reader.dispose();
			}
		}
		catch (IOException exception) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The uploaded file is not a valid image.", exception);
		}
	}

	private ResponseStatusException unsupportedImage() {
		return new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Only JPG and PNG profile photos are supported.");
	}

	private ResponseStatusException invalidImage() {
		return new ResponseStatusException(HttpStatus.BAD_REQUEST, "The uploaded file is not a valid image.");
	}

	private record ProcessedImage(String contentType, byte[] data) {
	}
}
