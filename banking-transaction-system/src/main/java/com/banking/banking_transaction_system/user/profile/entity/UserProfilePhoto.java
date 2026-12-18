package com.banking.banking_transaction_system.user.profile.entity;

import java.time.Instant;

import com.banking.banking_transaction_system.user.entity.UserEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import org.hibernate.annotations.Check;

@Entity
@Table(name = "user_profile_photos")
@Check(name = "ck_user_profile_photos_content_type", constraints = "content_type IN ('image/jpeg', 'image/png')")
public class UserProfilePhoto {

	@Id
	@Column(name = "user_id", nullable = false)
	private Long userId;

	@MapsId
	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_user_profile_photos_user"))
	private UserEntity user;

	@Column(name = "content_type", nullable = false, length = 32)
	private String contentType;

	@Column(name = "image_data", nullable = false, columnDefinition = "bytea")
	private byte[] imageData;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected UserProfilePhoto() {
	}

	public UserProfilePhoto(UserEntity user, String contentType, byte[] imageData, Instant updatedAt) {
		this.user = user;
		this.contentType = contentType;
		this.imageData = imageData;
		this.updatedAt = updatedAt;
	}

	public void replace(String contentType, byte[] imageData, Instant updatedAt) {
		this.contentType = contentType;
		this.imageData = imageData;
		this.updatedAt = updatedAt;
	}

	public String getContentType() {
		return contentType;
	}

	public byte[] getImageData() {
		return imageData;
	}
}
