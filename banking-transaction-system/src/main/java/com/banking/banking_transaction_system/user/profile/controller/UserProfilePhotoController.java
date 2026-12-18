package com.banking.banking_transaction_system.user.profile.controller;

import com.banking.banking_transaction_system.user.entity.UserEntity;
import com.banking.banking_transaction_system.user.profile.entity.UserProfilePhoto;
import com.banking.banking_transaction_system.user.profile.service.UserProfilePhotoService;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/profile/photo")
public class UserProfilePhotoController {

	private final UserProfilePhotoService photoService;

	public UserProfilePhotoController(UserProfilePhotoService photoService) {
		this.photoService = photoService;
	}

	@GetMapping
	public ResponseEntity<byte[]> getPhoto(@AuthenticationPrincipal UserEntity user) {
		UserProfilePhoto photo = photoService.getForUser(user.getId());
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(photo.getContentType()))
				.cacheControl(CacheControl.noStore())
				.header("X-Content-Type-Options", "nosniff")
				.body(photo.getImageData());
	}

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void uploadPhoto(
			@AuthenticationPrincipal UserEntity user,
			@RequestParam("file") MultipartFile file) {
		photoService.saveForUser(user, file);
	}

	@DeleteMapping
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deletePhoto(@AuthenticationPrincipal UserEntity user) {
		photoService.deleteForUser(user.getId());
	}
}
